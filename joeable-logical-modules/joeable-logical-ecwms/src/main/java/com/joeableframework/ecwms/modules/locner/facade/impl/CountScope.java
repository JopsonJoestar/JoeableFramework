package com.joeableframework.ecwms.modules.locner.facade.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.common.enums.LocnerCountStatusEnum;
import com.joeableframework.ecwms.common.enums.LocnerCountTypeEnum;
import com.joeableframework.ecwms.common.enums.LocnerMoveStatusEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareZone;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.basedata.service.ISkuService;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.basedata.service.IWareZoneService;
import com.joeableframework.ecwms.modules.locin.facade.impl.InboundCatalog;
import com.joeableframework.ecwms.modules.locner.convert.LocnerCountItemConvert;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCount;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCountItem;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMoveItem;
import com.joeableframework.ecwms.modules.locner.service.ILocnerCountItemService;
import com.joeableframework.ecwms.modules.locner.service.ILocnerCountService;
import com.joeableframework.ecwms.modules.locner.service.ILocnerMoveItemService;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockOriginService;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
class CountScope {

    private final BaseAccess access;
    private final InboundCatalog catalog;
    private final IWareZoneService wareZoneService;
    private final IWareBinService wareBinService;
    private final ISkuService skuService;
    private final IStockItemService stockService;
    private final IStockOriginService originService;
    private final ILocnerCountService countService;
    private final ILocnerCountItemService itemService;
    private final ILocnerMoveItemService moveService;
    private final LocnerCountItemConvert convert;
    private final FrozenWork frozenWork;

    /** 现场能识别的最小盘点组。库龄及来源保留在每条快照中，不影响现场合并计数。 */
    @Value
    static class GroupKey {
        String bin;
        String entruster;
        String shipper;
        String supplier;
        String sku;
        String pack;
        String batch;
        String pallet;
        LocalDate production;
        LocalDate expiry;
        String country;
        Boolean bonded;
        QcStatusEnum qc;
        String qtyUnit;
        String pieceUnit;
        String weightUnit;
        String volumeUnit;
        String areaUnit;
    }

    static GroupKey key(LocnerCountItem row) {
        return new GroupKey(row.getWareBinId(), row.getEntrusterId(), row.getShipperId(), row.getSupplierId(),
                row.getSkuId(), row.getPackId(), row.getBatchNo(), row.getPalletNo(), row.getProductionDate(),
                row.getExpiryDate(), row.getCountryCode(), row.getBonded(), row.getQcStatus(), row.getQtyUnit(),
                row.getPieceUnit(), row.getWeightUnit(), row.getVolumeUnit(), row.getAreaUnit());
    }

    static Map<String, List<LocnerCountItem>> groups(List<LocnerCountItem> rows) {
        return rows.stream().collect(Collectors.groupingBy(LocnerCountItem::getCountGroupId,
                LinkedHashMap::new, Collectors.toList()));
    }

    static BigDecimal total(List<LocnerCountItem> rows) {
        return rows.stream().map(LocnerCountItem::getStockQty).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    void validate(LocnerCount count) {
        if (count.getPutStartTime() != null && count.getPutEndTime() != null
                && count.getPutStartTime().isAfter(count.getPutEndTime())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "上架时间范围无效");
        }
        if (count.getLocnerCountType() == LocnerCountTypeEnum.MOVEMENT
                && (count.getEventStartTime() == null || count.getEventEndTime() == null ||
                count.getEventStartTime().isAfter(count.getEventEndTime()))) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "异动盘点必须选择有效的异动起止时间");
        }
        if (count.getWareZoneId() != null && !wareZoneService.exists(Wrappers.<WareZone>lambdaQuery()
                .eq(WareZone::getWarehouseId, count.getWarehouseId()).eq(WareZone::getWareZoneId, count.getWareZoneId()))) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "库区不属于当前仓库");
        }
        if (count.getWareBinId() != null && !wareBinService.exists(Wrappers.<WareBin>lambdaQuery()
                .eq(WareBin::getWarehouseId, count.getWarehouseId()).eq(WareBin::getWareBinId, count.getWareBinId())
                .eq(count.getWareZoneId() != null, WareBin::getWareZoneId, count.getWareZoneId()))) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "库位不在盘点范围");
        }
        if (count.getEntrusterId() != null) {
            access.requireService(count.getWarehouseId(), count.getEntrusterId());
            catalog.requirePartner(count.getEntrusterId(), count.getShipperId(), CustomerTypeEnum.SHIPPER);
            catalog.requirePartner(count.getEntrusterId(), count.getSupplierId(), CustomerTypeEnum.SUPPLIER);
        } else if (count.getShipperId() != null || count.getSupplierId() != null || count.getSkuId() != null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "按货主、供应商或商品盘点需指定委托人");
        }
        if (count.getSkuId() != null && skuService.getOptById(count.getSkuId())
                .filter(sku -> count.getEntrusterId().equals(sku.getEntrusterId())).isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "商品不属于指定委托人");
        }
    }

    /** 生成计划固定库位集合，后续复核沿用这一集合，包括原来为空的库位。 */
    List<LocnerCountItem> snapshot(LocnerCount count, Warehouse warehouse, Set<String> plannedBins) {
        if (plannedBins == null) {
            validate(count);
        }
        var bins = wareBinService.list(Wrappers.<WareBin>lambdaQuery()
                .eq(WareBin::getWarehouseId, count.getWarehouseId())
                .eq(count.getWareZoneId() != null, WareBin::getWareZoneId, count.getWareZoneId())
                .eq(count.getWareBinId() != null, WareBin::getWareBinId, count.getWareBinId())
                .in(plannedBins != null, WareBin::getWareBinId, plannedBins)
                .orderByAsc(WareBin::getWareBinCode));
        var codes = bins.stream().collect(Collectors.toMap(WareBin::getWareBinId, WareBin::getWareBinCode));
        if (bins.isEmpty() || plannedBins != null && codes.size() != plannedBins.size()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "盘点范围内没有库位或库位已经变更");
        }
        var stocks = selected(count, codes.keySet());
        var origins = originService.listByIds(stocks.stream().map(StockItem::getStockOriginId).distinct().toList())
                .stream().collect(Collectors.toMap(StockOrigin::getStockOriginId, Function.identity()));
        if (count.getBatchNo() != null || count.getSupplierId() != null) {
            stocks = stocks.stream().filter(stock -> {
                var origin = origins.get(stock.getStockOriginId());
                return (count.getBatchNo() == null || count.getBatchNo().equals(origin.getBatchNo()))
                        && (count.getSupplierId() == null || count.getSupplierId().equals(origin.getSupplierId()));
            }).toList();
        }
        // 盘点只能以完整实物分组为准。范围内若存在无权操作的来源，整单拒绝，避免把不可见库存当成盘盈。
        stocks.forEach(stock -> access.requireVisible(stock.getSysOrgCode(), stock.getCreateId()));
        var occupied = stocks.stream().map(StockItem::getWareBinId).collect(Collectors.toSet());
        boolean filtered = count.getLocnerCountType() == LocnerCountTypeEnum.MOVEMENT ||
                count.getEntrusterId() != null || count.getPalletNo() != null || count.getBatchNo() != null ||
                count.getQcStatus() != null || count.getPutStartTime() != null || count.getPutEndTime() != null;
        Set<String> positions = plannedBins == null && filtered && count.getWareBinId() == null ? occupied : codes.keySet();
        if (positions.isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "该范围内没有待盘库存");
        }
        Map<String, String> frozenIds = Map.of();
        if (plannedBins == null) {
            rejectOverlap(count, positions);
            if (Boolean.TRUE.equals(count.getFreezeScope()) && !stocks.isEmpty()) {
                frozenIds = frozenWork.freezeCount(warehouse, count.getLocnerCountId(), stocks);
            }
        }
        List<LocnerCountItem> rows = new ArrayList<>();
        for (var stock : stocks) {
            var line = convert.snapshot(stock, origins.get(stock.getStockOriginId()));
            line.setLocnerFrozenItemId(frozenIds.get(stock.getStockItemId()));
            line.setFrozen(line.getLocnerFrozenItemId() != null);
            rows.add(line);
        }
        for (var bin : bins) {
            if (positions.contains(bin.getWareBinId()) && !occupied.contains(bin.getWareBinId())) {
                var empty = new LocnerCountItem();
                empty.setWareBinId(bin.getWareBinId());
                empty.setStockQty(BigDecimal.ZERO);
                empty.setSysOrgCode(count.getSysOrgCode());
                rows.add(empty);
            }
        }
        var groupIds = new HashMap<GroupKey, String>();
        for (var row : rows) {
            row.setLocnerCountId(count.getLocnerCountId());
            row.setLocnerCountStatus(LocnerCountStatusEnum.PLANNED);
            row.setWareBinCode(codes.get(row.getWareBinId()));
            row.setRoundNo(1);
            row.setCountGroupId(groupIds.computeIfAbsent(key(row), ignored -> IdUtil.fastSimpleUUID()));
        }
        return rows;
    }

    private List<StockItem> selected(LocnerCount count, Set<String> bins) {
        var query = Wrappers.<StockItem>lambdaQuery().eq(StockItem::getWarehouseId, count.getWarehouseId())
                .eq(StockItem::getStockStage, StockStageEnum.STORED).gt(StockItem::getStockQty, BigDecimal.ZERO)
                .in(StockItem::getWareBinId, bins)
                .eq(count.getEntrusterId() != null, StockItem::getEntrusterId, count.getEntrusterId())
                .eq(count.getShipperId() != null, StockItem::getShipperId, count.getShipperId())
                .eq(count.getSkuId() != null, StockItem::getSkuId, count.getSkuId())
                .eq(count.getPalletNo() != null, StockItem::getPalletNo, count.getPalletNo())
                .eq(count.getQcStatus() != null, StockItem::getQcStatus, count.getQcStatus())
                .ge(count.getPutStartTime() != null, StockItem::getPutTime, count.getPutStartTime())
                .le(count.getPutEndTime() != null, StockItem::getPutTime, count.getPutEndTime());
        if (count.getLocnerCountType() == LocnerCountTypeEnum.MOVEMENT) {
            var ids = countService.listChangedStockIds(count);
            if (ids.isEmpty()) {
                return List.of();
            }
            query.in(StockItem::getStockItemId, ids);
        }
        return stockService.list(query.orderByAsc(StockItem::getStockItemId).last("FOR UPDATE"));
    }

    private void rejectOverlap(LocnerCount count, Set<String> bins) {
        var active = countService.list(Wrappers.<LocnerCount>lambdaQuery().select(LocnerCount::getLocnerCountId)
                .eq(LocnerCount::getWarehouseId, count.getWarehouseId()).isNull(LocnerCount::getParentCountId)
                .in(LocnerCount::getLocnerCountStatus, LocnerCountStatusEnum.PLANNED, LocnerCountStatusEnum.COUNTED));
        if (!active.isEmpty() && itemService.exists(Wrappers.<LocnerCountItem>lambdaQuery()
                .in(LocnerCountItem::getLocnerCountId, active.stream().map(LocnerCount::getLocnerCountId).toList())
                .in(LocnerCountItem::getWareBinId, bins))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "库位已有未结束的盘点任务");
        }
        if (Boolean.TRUE.equals(count.getFreezeScope()) && moveService.exists(Wrappers.<LocnerMoveItem>lambdaQuery()
                .in(LocnerMoveItem::getLocnerMoveStatus, LocnerMoveStatusEnum.AUDITED, LocnerMoveStatusEnum.MOVING)
                .and(q -> q.in(LocnerMoveItem::getSourceWareBinId, bins).or().in(LocnerMoveItem::getTargetWareBinId, bins)))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "请先完成或取消盘点范围内的移仓计划");
        }
    }
}
