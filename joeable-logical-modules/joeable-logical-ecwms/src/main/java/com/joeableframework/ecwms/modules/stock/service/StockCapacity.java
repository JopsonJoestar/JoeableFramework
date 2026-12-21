package com.joeableframework.ecwms.modules.stock.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocnerMoveStatusEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareZone;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.basedata.service.IUnitService;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.basedata.service.IWareZoneService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobPlanItem;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobPlanItemService;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMoveItem;
import com.joeableframework.ecwms.modules.locner.service.ILocnerMoveItemService;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.BinOccupancy;
import com.joeableframework.ecwms.modules.rule.engine.put.PutRuleEngine;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 推荐与执行都从实物和未执行计划读取占用。执行阶段只检查实际目标，忽略可选的偏好条件。 */
@Component
@RequiredArgsConstructor
public class StockCapacity {

    private final IWareBinService wareBinService;
    private final IWareZoneService wareZoneService;
    private final IUnitService unitService;
    private final IStockItemService stockItemService;
    private final IStockOriginService stockOriginService;
    private final ILocinJobPlanItemService locinJobPlanItemService;

    private final ILocnerMoveItemService moveItemService;
    private final IWarehouseService warehouseService;
    private final BaseAccess access;

    public Warehouse lockWarehouse(String warehouseId) {
        var warehouse = warehouseService.getOneOpt(Wrappers.<Warehouse>lambdaQuery()
                        .eq(Warehouse::getWarehouseId, warehouseId).last("FOR UPDATE"))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "仓库不存在"));
        access.requireVisible(warehouse.getSysOrgCode(), warehouse.getCreateId());
        if (!Boolean.TRUE.equals(warehouse.getEnabled())) {
            throw new BusinessException(ResultCode.RESOURCE_DISABLED, "仓库已停用");
        }
        return warehouse;
    }

    @Value
    public static class Space {
        Map<String, WareBin> bins;
        Map<String, WareZone> zones;
        Map<String, Unit> units;
        List<BinOccupancy> contents;

        public int precision(StockItem source) {
            Unit unit = units.get(source.getQtyUnit());
            if (unit == null || unit.getDecimalPlaces() == null) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "缺少库存计量精度");
            }
            return unit.getDecimalPlaces();
        }
    }

    /** 仓库锁防止并行过账。目标库位行同时加锁，防止在途修改容量。 */
    public Space load(String warehouseId, Set<String> targets, boolean write) {
        var binRows = wareBinService.list(Wrappers.<WareBin>lambdaQuery().eq(WareBin::getWarehouseId, warehouseId)
                .in(!targets.isEmpty(), WareBin::getWareBinId, targets)
                .orderByAsc(WareBin::getWareBinId).last(write, "FOR UPDATE"));
        var zoneRows = wareZoneService.list(Wrappers.<WareZone>lambdaQuery().eq(WareZone::getWarehouseId, warehouseId)
                .orderByAsc(WareZone::getWareZoneId).last(write, "FOR UPDATE"));
        var loginUser = SecurityUtil.requireLoginUser();
        var byZone = zoneRows.stream().filter(z -> BaseAccess.visible(loginUser, z.getSysOrgCode(), z.getCreateId()))
                .collect(Collectors.toMap(WareZone::getWareZoneId, Function.identity()));
        var byBin = binRows.stream().filter(b -> byZone.containsKey(b.getWareZoneId()))
                .filter(b -> BaseAccess.visible(loginUser, b.getSysOrgCode(), b.getCreateId()))
                .collect(Collectors.toMap(WareBin::getWareBinId, Function.identity()));
        if (!byBin.keySet().containsAll(targets)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "目标库位不属于当前仓库或无权使用");
        }
        var byUnit = unitService.list(Wrappers.lambdaQuery()).stream().collect(Collectors.toMap(Unit::getUnitCode, Function.identity()));
        var space = new Space(byBin, byZone, byUnit, new ArrayList<>());
        if (!byBin.isEmpty()) {
            addOccupancy(space, targets, warehouseId, write);
        }
        return space;
    }

    private void addOccupancy(Space space, Set<String> targets, String warehouseId, boolean write) {
        var stored = stockItemService.list(Wrappers.<StockItem>lambdaQuery().eq(StockItem::getWarehouseId, warehouseId)
                .in(!targets.isEmpty(), StockItem::getWareBinId, targets)
                .ne(targets.isEmpty(), StockItem::getStockStage, StockStageEnum.RECEIVING)
                .gt(StockItem::getStockQty, BigDecimal.ZERO));
        var activePlans = locinJobPlanItemService.listPendingByBins(space.getBins().keySet());
        var transfers = moveItemService.list(Wrappers.<LocnerMoveItem>lambdaQuery()
                .in(LocnerMoveItem::getTargetWareBinId, space.getBins().keySet())
                .in(LocnerMoveItem::getLocnerMoveStatus, LocnerMoveStatusEnum.AUDITED, LocnerMoveStatusEnum.MOVING));
        var pendingIds = activePlans.stream().map(LocinJobPlanItem::getSourceStockItemId).collect(Collectors.toSet());
        transfers.forEach(plan -> pendingIds.add(plan.getStockItemId()));
        var pending = stockItemService.listByIds(pendingIds)
                .stream().collect(Collectors.toMap(StockItem::getStockItemId, Function.identity()));
        var sourceIds = stored.stream().map(StockItem::getStockOriginId).collect(Collectors.toSet());
        pending.values().forEach(s -> sourceIds.add(s.getStockOriginId()));
        var originMap = stockOriginService.listByIds(sourceIds).stream().collect(Collectors.toMap(StockOrigin::getStockOriginId, Function.identity()));
        for (StockItem item : stored) {
            if (space.getBins().containsKey(item.getWareBinId())) {
                space.getContents().add(occupancy(space, item, originMap.get(item.getStockOriginId()), item.getWareBinId(),
                        StockMeasure.remaining(item), false));
            }
        }
        for (var plan : activePlans) {
            var item = pending.get(plan.getSourceStockItemId());
            if (item == null || !warehouseId.equals(item.getWarehouseId())) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "上架计划缺少对应库存");
            }
            space.getContents().add(occupancy(space, item, originMap.get(item.getStockOriginId()), plan.getWareBinId(),
                    StockMeasure.outstanding(plan), true));
        }
        for (var plan : transfers) {
            var item = pending.get(plan.getStockItemId());
            if (item == null || !warehouseId.equals(item.getWarehouseId())) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "移仓计划缺少对应库存");
            }
            var row = occupancy(space, item, originMap.get(item.getStockOriginId()), plan.getTargetWareBinId(),
                    StockMeasure.outstanding(plan), true);
            row.setPalletNo(plan.getTargetPalletNo());
            // 同库位换托时，数量和实测值已经计入现存库存，仅预留新增托位。
            if (plan.getTargetWareBinId().equals(item.getWareBinId())) {
                row.setQty(BigDecimal.ZERO);
                row.setArea(BigDecimal.ZERO);
                row.setVolume(BigDecimal.ZERO);
                row.setGross(BigDecimal.ZERO);
            }
            space.getContents().add(row);
        }
        if (write) {
            var grouped = space.getContents().stream().collect(Collectors.groupingBy(BinOccupancy::getWareBinId));
            grouped.forEach((binId, rows) -> checkCapacity(space.getBins().get(binId), rows));
            checkPallets(warehouseId, stored);
        }
    }

    private void checkPallets(String warehouseId, List<StockItem> changed) {
        var pallets = changed.stream().map(StockItem::getPalletNo).filter(StrUtil::isNotBlank).collect(Collectors.toSet());
        if (pallets.isEmpty()) {
            return;
        }
        var positions = stockItemService.list(Wrappers.<StockItem>lambdaQuery()
                .select(StockItem::getPalletNo, StockItem::getWareBinId)
                .eq(StockItem::getWarehouseId, warehouseId).in(StockItem::getPalletNo, pallets)
                .gt(StockItem::getStockQty, BigDecimal.ZERO));
        var byPallet = positions.stream().collect(Collectors.groupingBy(StockItem::getPalletNo,
                Collectors.mapping(StockItem::getWareBinId, Collectors.toSet())));
        if (byPallet.values().stream().anyMatch(locations -> locations.size() > 1)) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "同一实物托盘不能分放多个库位，请整托操作、换托或散放");
        }
    }

    private static BinOccupancy occupancy(Space space, StockItem stock, StockOrigin origin, String binId,
                                          StockMeasure values, boolean planned) {
        var bin = space.getBins().get(binId);
        var row = new BinOccupancy();
        row.setWareBinId(binId);
        row.setPlanned(planned);
        row.setEntrusterId(origin.getEntrusterId());
        row.setShipperId(origin.getShipperId());
        row.setSkuId(origin.getSkuId());
        row.setPackId(origin.getPackId());
        row.setSupplierId(origin.getSupplierId());
        row.setBatchNo(origin.getBatchNo());
        row.setProductionDate(origin.getProductionDate());
        row.setPalletNo(stock.getPalletNo());
        var units = space.getUnits();
        row.setQty(PutRuleEngine.convert(units, stock.getQtyUnit(), bin.getQtyUnit(), values.getQty(), RoundingMode.CEILING));
        row.setArea(converted(units, stock.getAreaUnit(), bin.getAreaUnit(), values.getArea(), origin.getConvertedArea(), values.getQty()));
        row.setVolume(converted(units, stock.getVolumeUnit(), bin.getVolumeUnit(), values.getVolume(), origin.getConvertedVolume(), values.getQty()));
        row.setGross(converted(units, stock.getWeightUnit(), bin.getWeightUnit(), values.getGross(), origin.getConvertedGrossWeight(), values.getQty()));
        return row;
    }

    private static BigDecimal converted(Map<String, Unit> units, String from, String to, BigDecimal actual,
                                        BigDecimal perUnit, BigDecimal qty) {
        BigDecimal amount = actual != null || perUnit == null ? actual : perUnit.multiply(qty);
        return amount == null || amount.signum() <= 0 ? null : PutRuleEngine.convert(units, from, to, amount, RoundingMode.CEILING);
    }

    public static void checkCapacity(WareBin bin, List<BinOccupancy> contents) {
        if (!Boolean.TRUE.equals(bin.getEnabled())) {
            throw new BusinessException(ResultCode.RESOURCE_DISABLED, "目标库位已停用");
        }
        checkLimit(bin.getMaxQty(), contents, BinOccupancy::getQty, "数量");
        checkLimit(bin.getMaxArea(), contents, BinOccupancy::getArea, "面积");
        checkLimit(bin.getMaxVolume(), contents, BinOccupancy::getVolume, "体积");
        checkLimit(bin.getMaxWeight(), contents, BinOccupancy::getGross, "毛重");
        long pallets = contents.stream().map(BinOccupancy::getPalletNo).filter(StrUtil::isNotBlank).distinct().count();
        if (bin.getMaxPalletQty() != null && BigDecimal.valueOf(pallets).compareTo(bin.getMaxPalletQty()) > 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "托盘数超过库位上限");
        }
    }

    private static void checkLimit(BigDecimal limit, Collection<BinOccupancy> contents,
                                   Function<BinOccupancy, BigDecimal> measure, String label) {
        if (limit == null) {
            return;
        }
        BigDecimal used = BigDecimal.ZERO;
        for (var occupancy : contents) {
            BigDecimal value = measure.apply(occupancy);
            if (value == null) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, label + "资料不足或计量单位无法换算");
            }
            used = used.add(value);
        }
        if (used.compareTo(limit) > 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, label + "超过库位上限");
        }
    }
}
