package com.joeableframework.ecwms.modules.locner.facade.support;

import cn.hutool.core.util.StrUtil;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocnerCountStatusEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.catalog.StandardDataValidator;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.locner.convert.LocnerCountItemConvert;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountAllocationParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountSettleParam;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCount;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCountItem;
import com.joeableframework.ecwms.modules.locner.service.ILocnerCountItemService;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import com.joeableframework.ecwms.modules.stock.measure.StockMeasure;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockOriginService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class LocnerCountPosting {

    private final DataAccessScope dataAccessScope;
    private final StandardDataValidator standardDataValidator;
    private final IStockOriginService originService;
    private final IStockItemService stockService;
    private final ILocnerCountItemService itemService;
    private final LocnerFrozenPosting locnerFrozenPosting;
    private final StockLedger stockLedger;
    private final StockCapacity stockCapacity;
    private final LocnerCountCatalog locnerCountCatalog;
    private final LocnerCountItemConvert locnerCountItemConvert;

    public List<StockItem> release(LocnerCount count, Warehouse warehouse, List<LocnerCountItem> rows) {
        var ids = rows.stream().map(LocnerCountItem::getStockItemId).filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        var stocks = stockService.listByWarehouseAndIds(warehouse.getWarehouseId(), ids, true);
        if (stocks.size() != ids.size()) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT, "被盘库存发生变更");
        }
        stocks.forEach(stock -> dataAccessScope.requireVisible(stock.getSysOrgCode(), stock.getCreateId()));
        if (Boolean.TRUE.equals(count.getFreezeScope())) {
            locnerFrozenPosting.releaseCount(warehouse, count.getLocnerCountId(), stocks);
        }
        return stocks;
    }

    /** 必须逐组平衡。A 位盘亏和 B 位盘盈同时存在时各自过账。 */
    public static void allocate(List<LocnerCountItem> rows, List<CountAllocationParam> allocations) {
        Map<String, BigDecimal> losses = new HashMap<>();
        for (var input : allocations) {
            if (losses.put(input.getLocnerCountItemId(), input.getLossQty()) != null) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "同一盘点来源不能重复分摊");
            }
        }
        for (var group : LocnerCountScope.groups(rows).values()) {
            var expected = LocnerCountScope.total(group).subtract(group.getFirst().getGroupQty()).max(BigDecimal.ZERO);
            var assigned = BigDecimal.ZERO;
            for (var row : group) {
                var loss = Objects.requireNonNullElse(losses.remove(row.getLocnerCountItemId()), BigDecimal.ZERO);
                if (loss.signum() < 0 || loss.compareTo(row.getStockQty()) > 0) {
                    throw new BusinessException(ResultCode.INVALID_ARGUMENT, "分摊盘亏超过来源数量");
                }
                row.setLossQty(loss);
                assigned = assigned.add(loss);
            }
            if (expected.compareTo(assigned) != 0) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT,
                        group.getFirst().getWareBinCode() + " 分摊合计必须与该组盘亏量相等");
            }
        }
        if (!losses.isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "存在不属于本盘点单的差异明细");
        }
    }

    public void settle(LocnerCount count, Warehouse warehouse, List<LocnerCountItem> rows, CountSettleParam param) {
        allocate(rows, param.getAllocations());
        var groups = LocnerCountScope.groups(rows);
        boolean adjusted = groups.values().stream().anyMatch(group -> LocnerCountScope.total(group)
                .compareTo(group.getFirst().getGroupQty()) != 0);
        if (adjusted && StrUtil.isBlank(param.getReason())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请填写差异审核原因");
        }
        var stocks = release(count, warehouse, rows).stream()
                .collect(Collectors.toMap(StockItem::getStockItemId, Function.identity()));
        var event = adjusted ? stockLedger.begin("COUNT/" + count.getLocnerCountId() + "/" + param.getRequestKey(),
                param, warehouse.getWarehouseId(), warehouse.getSysOrgCode(), "w_locner_count",
                count.getLocnerCountId(), count.getLocnerCountNo()) : null;
        int sequence = 0;
        Set<String> targets = new HashSet<>();
        Map<String, Integer> precisions = new HashMap<>();
        for (var group : groups.values()) {
            var first = group.getFirst();
            var gain = first.getGroupQty().subtract(LocnerCountScope.total(group));
            for (var line : group) {
                var stock = stocks.get(line.getStockItemId());
                if (line.getLossQty().signum() > 0) {
                    var precision = precisions.computeIfAbsent(line.getQtyUnit(), code -> standardDataValidator.unit(code).getDecimalPlaces());
                    LocnerStockSource.checkAmount(line.getLossQty(), LocnerStockSource.free(stock), precision);
                    stockLedger.loss(event, ++sequence, stock, line.getLossQty(), line.getLocnerCountItemId());
                }
                if (stock != null) {
                    line.setCountQty(stock.getStockQty());
                    line.setCountPiece(stock.getStockPiece());
                    line.setCountVolume(stock.getStockVolume());
                    line.setCountNetWeight(stock.getStockNetWeight());
                    line.setCountGrossWeight(stock.getStockGrossWeight());
                    line.setCountArea(stock.getStockArea());
                } else {
                    line.setCountQty(BigDecimal.ZERO);
                }
                if (line == first && gain.signum() > 0) {
                    gain(warehouse, count, line, gain, event, ++sequence);
                    targets.add(line.getWareBinId());
                }
                line.setRemark(param.getReason());
                line.setLocnerCountStatus(LocnerCountStatusEnum.COMPLETED);
                if (!itemService.updateById(line)) {
                    throw new BusinessException(ResultCode.VERSION_CONFLICT);
                }
            }
        }
        if (!targets.isEmpty()) {
            stockCapacity.load(count.getWarehouseId(), targets, true);
        }
    }

    private void gain(Warehouse warehouse, LocnerCount count, LocnerCountItem line, BigDecimal qty,
                      StockEvent event, int lineNo) {
        var bin = locnerCountCatalog.position(count, line);
        var snapshot = locnerCountCatalog.snapshot(count, line, qty);
        var sku = snapshot.getSku();
        var origin = locnerCountItemConvert.gain(line, sku);
        origin.setWarehouseId(warehouse.getWarehouseId());
        origin.setRecordCode(warehouse.getRecordCode());
        origin.setCustomsEmsNo(warehouse.getCustomsEmsNo());
        origin.setPackSnapshot(snapshot.getPack());
        origin.setReceiveTime(event.getEventTime());
        if (!originService.save(origin)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        var stock = locnerCountItemConvert.balance(line);
        stock.setStockOriginId(origin.getStockOriginId());
        stock.setWarehouseId(warehouse.getWarehouseId());
        stock.setWareZoneId(bin.getWareZoneId());
        stock.setPutTime(event.getEventTime());
        stock.setStockQty(qty);
        stock.setStockPiece(portion(line, qty, line.getStockPiece(), BigDecimal.ONE));
        stock.setStockArea(portion(line, qty, line.getStockArea(), sku.getConvertedArea()));
        stock.setStockVolume(portion(line, qty, line.getStockVolume(), sku.getConvertedVolume()));
        stock.setStockGrossWeight(portion(line, qty, line.getStockGrossWeight(), sku.getConvertedGrossWeight()));
        stock.setStockNetWeight(portion(line, qty, line.getStockNetWeight(), sku.getConvertedNetWeight()));
        stockLedger.gain(event, lineNo, stock, line.getLocnerCountItemId());
        var amounts = StockMeasure.remaining(stock);
        line.setCountQty(line.getCountQty().add(qty));
        line.setCountPiece(combined(line.getCountPiece(), amounts.getPiece()));
        line.setCountArea(combined(line.getCountArea(), amounts.getArea()));
        line.setCountVolume(combined(line.getCountVolume(), amounts.getVolume()));
        line.setCountGrossWeight(combined(line.getCountGrossWeight(), amounts.getGross()));
        line.setCountNetWeight(combined(line.getCountNetWeight(), amounts.getNet()));
    }

    private static BigDecimal combined(BigDecimal measured, BigDecimal extra) {
        return measured == null || extra == null ? extra : measured.add(extra);
    }

    private static BigDecimal portion(LocnerCountItem line, BigDecimal gain, BigDecimal measured, BigDecimal standard) {
        if (line.getStockQty().signum() > 0) {
            return measured == null ? null : gain.multiply(measured).divide(line.getStockQty(), 6, RoundingMode.HALF_UP);
        }
        return standard == null ? null : gain.multiply(standard).setScale(6, RoundingMode.HALF_UP);
    }
}
