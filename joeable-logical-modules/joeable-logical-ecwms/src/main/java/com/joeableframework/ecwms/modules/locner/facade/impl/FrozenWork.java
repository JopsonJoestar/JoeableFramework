package com.joeableframework.ecwms.modules.locner.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocnerFrozenStatusEnum;
import com.joeableframework.ecwms.common.enums.LocnerFrozenTypeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.locner.convert.LocnerFrozenItemConvert;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerFrozen;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerFrozenItem;
import com.joeableframework.ecwms.modules.locner.service.ILocnerFrozenItemService;
import com.joeableframework.ecwms.modules.locner.service.ILocnerFrozenService;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.service.StockCapacity;
import com.joeableframework.ecwms.modules.stock.service.StockLedger;
import com.joeableframework.ecwms.modules.stock.service.StockMeasure;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 冻结及解冻与调用方的库存事务共用仓库锁。盘点单只能释放对应的专属冻结份额。 */
@Component
@RequiredArgsConstructor
public class FrozenWork {

    private final StockLedger stockLedger;
    private final StockCapacity stockCapacity;
    private final ILocnerFrozenService locnerFrozenService;
    private final ILocnerFrozenItemService locnerFrozenItemService;
    private final LocnerFrozenItemConvert locnerFrozenItemConvert;

    public Map<String, String> freezeCount(Warehouse warehouse, String locnerCountId, List<StockItem> stocks) {
        var eligible = stocks.stream().filter(s -> MoveFrozenStocks.free(s).signum() > 0).toList();
        if (eligible.isEmpty()) {
            return Map.of();
        }
        var header = new LocnerFrozen();
        header.setLocnerCountId(locnerCountId);
        header.setLocnerFrozenType(LocnerFrozenTypeEnum.COUNT);
        header.setRemark("盘点专属冻结");
        var amounts = eligible.stream().collect(Collectors.toMap(StockItem::getStockItemId, MoveFrozenStocks::free));
        return freeze(warehouse, header, eligible, amounts, "COUNT/FREEZE/" + locnerCountId, locnerCountId);
    }

    public void releaseCount(Warehouse warehouse, String locnerCountId, List<StockItem> stocks) {
        var header = locnerFrozenService.getOneOpt(Wrappers.<LocnerFrozen>lambdaQuery()
                .eq(LocnerFrozen::getWarehouseId, warehouse.getWarehouseId())
                .eq(LocnerFrozen::getLocnerCountId, locnerCountId)
                .eq(LocnerFrozen::getLocnerFrozenType, LocnerFrozenTypeEnum.COUNT)
                .eq(LocnerFrozen::getLocnerFrozenStatus, LocnerFrozenStatusEnum.FROZEN)).orElse(null);
        if (header == null) {
            return;
        }
        var rows = items(header.getLocnerFrozenId());
        var amounts = rows.stream().collect(Collectors.toMap(LocnerFrozenItem::getLocnerFrozenItemId, FrozenWork::remaining));
        var byStock = stocks.stream().collect(Collectors.toMap(StockItem::getStockItemId, Function.identity()));
        release(header, rows, byStock, amounts, "盘点结束", "COUNT/UNFREEZE/" + locnerCountId, locnerCountId);
    }

    List<LocnerFrozenItem> items(String frozenId) {
        return locnerFrozenItemService.list(Wrappers.<LocnerFrozenItem>lambdaQuery()
                .eq(LocnerFrozenItem::getLocnerFrozenId, frozenId)
                .orderByAsc(LocnerFrozenItem::getCreateTime, LocnerFrozenItem::getLocnerFrozenItemId));
    }

    Map<String, String> freeze(Warehouse warehouse, LocnerFrozen header, List<StockItem> stocks,
                              Map<String, BigDecimal> amounts, String key, Object request) {
        var space = stockCapacity.load(warehouse.getWarehouseId(), stocks.stream()
                .map(StockItem::getWareBinId).collect(Collectors.toSet()), false);
        header.setWarehouseId(warehouse.getWarehouseId());
        header.setSysOrgCode(warehouse.getSysOrgCode());
        header.setLocnerFrozenNo(locnerFrozenService.getNextNumber(warehouse.getWarehouseCode(), warehouse.getTimeZone()));
        header.setLocnerFrozenStatus(LocnerFrozenStatusEnum.FROZEN);
        header.setAuditId(SecurityUtil.requireLoginUser().getSysUserId());
        header.setAuditTime(LocalDateTime.now());
        var rows = new ArrayList<LocnerFrozenItem>();
        for (var stock : stocks) {
            var amount = amounts.get(stock.getStockItemId());
            MoveFrozenStocks.checkAmount(amount, MoveFrozenStocks.free(stock), space.precision(stock));
            var measure = StockMeasure.remaining(stock).take(amount);
            var line = locnerFrozenItemConvert.toEntity(stock);
            line.setWareBinCode(space.getBins().get(stock.getWareBinId()).getWareBinCode());
            line.setLocnerFrozenStatus(LocnerFrozenStatusEnum.FROZEN);
            line.setFrozenQty(amount);
            line.setFrozenPiece(measure.getPiece());
            line.setFrozenVolume(measure.getVolume());
            line.setFrozenNetWeight(measure.getNet());
            line.setFrozenGrossWeight(measure.getGross());
            line.setUnfrozenQty(BigDecimal.ZERO);
            line.setFrozenId(header.getAuditId());
            line.setFrozenTime(header.getAuditTime());
            rows.add(line);
        }
        header.setEntrusterId(MoveFrozenStocks.common(stocks, StockItem::getEntrusterId));
        header.setShipperId(MoveFrozenStocks.common(stocks, StockItem::getShipperId));
        header.setQtyUnit(MoveFrozenStocks.common(stocks, StockItem::getQtyUnit));
        header.setPieceUnit(MoveFrozenStocks.common(stocks, StockItem::getPieceUnit));
        header.setWeightUnit(MoveFrozenStocks.common(stocks, StockItem::getWeightUnit));
        header.setVolumeUnit(MoveFrozenStocks.common(stocks, StockItem::getVolumeUnit));
        header.setFrozenQty(MoveFrozenStocks.sum(header.getQtyUnit(), rows, LocnerFrozenItem::getFrozenQty));
        header.setFrozenPiece(MoveFrozenStocks.sum(header.getPieceUnit(), rows, LocnerFrozenItem::getFrozenPiece));
        header.setFrozenVolume(MoveFrozenStocks.sum(header.getVolumeUnit(), rows, LocnerFrozenItem::getFrozenVolume));
        header.setFrozenNetWeight(MoveFrozenStocks.sum(header.getWeightUnit(), rows, LocnerFrozenItem::getFrozenNetWeight));
        header.setFrozenGrossWeight(MoveFrozenStocks.sum(header.getWeightUnit(), rows, LocnerFrozenItem::getFrozenGrossWeight));
        MoveFrozenStocks.saved(locnerFrozenService.save(header));
        var event = event(header, key, request);
        var result = new HashMap<String, String>();
        for (int i = 0; i < rows.size(); i++) {
            var row = rows.get(i);
            row.setLocnerFrozenId(header.getLocnerFrozenId());
            MoveFrozenStocks.saved(locnerFrozenItemService.save(row));
            stockLedger.freeze(event, i + 1, stocks.get(i), row.getFrozenQty(), row.getLocnerFrozenItemId());
            result.put(row.getStockItemId(), row.getLocnerFrozenItemId());
        }
        return result;
    }

    static BigDecimal remaining(LocnerFrozenItem line) {
        return line.getFrozenQty().subtract(line.getUnfrozenQty());
    }

    void release(LocnerFrozen header, List<LocnerFrozenItem> rows, Map<String, StockItem> stocks,
                 Map<String, BigDecimal> amounts, String reason, String key, Object request) {
        var event = event(header, key, request);
        int lineNo = 0;
        var space = stockCapacity.load(header.getWarehouseId(),
                rows.stream().map(LocnerFrozenItem::getWareBinId).collect(Collectors.toSet()), false);
        for (var row : rows) {
            BigDecimal qty = amounts.get(row.getLocnerFrozenItemId());
            if (qty == null) {
                continue;
            }
            var stock = stocks.get(row.getStockItemId());
            if (stock == null || !header.getWarehouseId().equals(stock.getWarehouseId())
                    || !row.getWareBinId().equals(stock.getWareBinId())) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "冻结库存与原单不符");
            }
            MoveFrozenStocks.checkAmount(qty, remaining(row), space.precision(stock));
            stockLedger.freeze(event, ++lineNo, stock, qty.negate(), row.getLocnerFrozenItemId());
            row.setUnfrozenQty(row.getUnfrozenQty().add(qty));
            row.setUnfrozenReason(reason);
            row.setUnfrozenTime(event.getEventTime());
            row.setUnfrozenId(event.getOperatorId());
            row.setLocnerFrozenStatus(remaining(row).signum() == 0
                    ? LocnerFrozenStatusEnum.RELEASED : LocnerFrozenStatusEnum.RELEASING);
            MoveFrozenStocks.updated(locnerFrozenItemService.updateById(row));
        }
        if (lineNo != amounts.size()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "解冻明细必须属于当前冻结单");
        }
        header.setLocnerFrozenStatus(rows.stream().allMatch(r -> remaining(r).signum() == 0)
                ? LocnerFrozenStatusEnum.RELEASED : LocnerFrozenStatusEnum.RELEASING);
        MoveFrozenStocks.updated(locnerFrozenService.updateById(header));
    }

    private StockEvent event(LocnerFrozen header, String key, Object request) {
        return stockLedger.begin(key, request, header.getWarehouseId(), header.getSysOrgCode(),
                "w_locner_frozen", header.getLocnerFrozenId(), header.getLocnerFrozenNo());
    }
}
