package com.joeableframework.ecwms.modules.locner.facade.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocnerMoveStatusEnum;
import com.joeableframework.ecwms.common.enums.LocnerMoveTypeEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.WareZoneModeEnum;
import com.joeableframework.ecwms.common.enums.WareZoneTypeEnum;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.locner.convert.LocnerMoveItemConvert;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MovePlanParam;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMove;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMoveItem;
import com.joeableframework.ecwms.modules.locner.service.ILocnerMoveItemService;
import com.joeableframework.ecwms.modules.locner.service.ILocnerMoveService;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockOriginService;
import com.joeableframework.ecwms.modules.stock.service.StockCapacity;
import com.joeableframework.ecwms.modules.stock.service.StockLedger;
import com.joeableframework.ecwms.modules.stock.service.StockMeasure;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 移仓按原余额分行保留来源。审核预占，确认后再写入实际目标和核销计划。 */
@Component
@RequiredArgsConstructor
class MoveWork {

    private final BaseAccess access;
    private final CountGuard countGuard;
    private final MoveFrozenStocks moveFrozenStocks;
    private final IStockItemService stockItemService;
    private final IStockOriginService stockOriginService;
    private final StockCapacity stockCapacity;
    private final StockLedger stockLedger;
    private final ILocnerMoveService locnerMoveService;
    private final ILocnerMoveItemService locnerMoveItemService;
    private final LocnerMoveItemConvert locnerMoveItemConvert;

    @Value
    static class Context {
        Map<String, StockItem> stocks;
        StockCapacity.Space space;
        Map<String, StockOrigin> origins;
    }

    List<LocnerMoveItem> items(String moveId) {
        return locnerMoveItemService.list(Wrappers.<LocnerMoveItem>lambdaQuery()
                .eq(LocnerMoveItem::getLocnerMoveId, moveId)
                .orderByAsc(LocnerMoveItem::getCreateTime, LocnerMoveItem::getLocnerMoveItemId));
    }

    private Context load(String warehouseId, List<String> ids, Set<String> targets) {
        var stocks = moveFrozenStocks.load(warehouseId, ids, true);
        stocks.values().stream().map(StockItem::getEntrusterId).distinct()
                .forEach(id -> access.requireService(warehouseId, id));
        targets.forEach(id -> countGuard.checkWrite(warehouseId, id));
        var positions = new HashSet<>(targets);
        stocks.values().forEach(s -> positions.add(s.getWareBinId()));
        var space = stockCapacity.load(warehouseId, positions, false);
        var origins = stockOriginService.listByIds(stocks.values().stream().map(StockItem::getStockOriginId)
                .collect(Collectors.toSet())).stream().collect(Collectors.toMap(StockOrigin::getStockOriginId, Function.identity()));
        return new Context(stocks, space, origins);
    }

    List<LocnerMoveItem> prepare(LocnerMove head, List<MovePlanParam> plans) {
        var context = load(head.getWarehouseId(), plans.stream().map(MovePlanParam::getStockItemId).toList(),
                plans.stream().map(MovePlanParam::getTargetWareBinId).collect(Collectors.toSet()));
        var lines = new ArrayList<LocnerMoveItem>();
        for (var plan : plans) {
            var source = context.getStocks().get(plan.getStockItemId());
            MoveFrozenStocks.version(plan.getVersion(), source.getVersion());
            var line = locnerMoveItemConvert.toEntity(source);
            line.setSourceWareBinCode(context.getSpace().getBins().get(source.getWareBinId()).getWareBinCode());
            line.setTargetWareBinId(plan.getTargetWareBinId());
            line.setTargetWareBinCode(context.getSpace().getBins().get(plan.getTargetWareBinId()).getWareBinCode());
            line.setTargetPalletNo(StrUtil.emptyToNull(plan.getTargetPalletNo()));
            line.setPlanQty(plan.getPlanQty());
            line.setMoveQty(BigDecimal.ZERO);
            line.setCancelQty(BigDecimal.ZERO);
            line.setLocnerMoveStatus(LocnerMoveStatusEnum.DRAFT);
            plan(head, context, line);
            lines.add(line);
        }
        var stocks = List.copyOf(context.getStocks().values());
        head.setEntrusterId(MoveFrozenStocks.common(stocks, StockItem::getEntrusterId));
        head.setShipperId(MoveFrozenStocks.common(stocks, StockItem::getShipperId));
        head.setSupplierId(MoveFrozenStocks.common(List.copyOf(context.getOrigins().values()), StockOrigin::getSupplierId));
        head.setQtyUnit(MoveFrozenStocks.common(stocks, StockItem::getQtyUnit));
        head.setPieceUnit(MoveFrozenStocks.common(stocks, StockItem::getPieceUnit));
        head.setWeightUnit(MoveFrozenStocks.common(stocks, StockItem::getWeightUnit));
        head.setVolumeUnit(MoveFrozenStocks.common(stocks, StockItem::getVolumeUnit));
        totals(head, lines);
        return lines;
    }

    void saveLines(String moveId, List<LocnerMoveItem> lines) {
        for (var line : lines) {
            line.setLocnerMoveId(moveId);
            MoveFrozenStocks.saved(locnerMoveItemService.save(line));
        }
    }

    private void plan(LocnerMove head, Context context, LocnerMoveItem line) {
        var source = context.getStocks().get(line.getStockItemId());
        validatePosition(head, context, line, source);
        MoveFrozenStocks.checkAmount(line.getPlanQty(), MoveFrozenStocks.free(source), context.getSpace().precision(source));
        var measure = StockMeasure.remaining(source).take(line.getPlanQty());
        line.setPlanPiece(measure.getPiece());
        line.setPlanArea(measure.getArea());
        line.setPlanVolume(measure.getVolume());
        line.setPlanNetWeight(measure.getNet());
        line.setPlanGrossWeight(measure.getGross());
    }

    private void validatePosition(LocnerMove head, Context context, LocnerMoveItem line, StockItem source) {
        var space = context.getSpace();
        var original = space.getBins().get(source.getWareBinId());
        var target = space.getBins().get(line.getTargetWareBinId());
        var zone = space.getZones().get(target.getWareZoneId());
        var origin = context.getOrigins().get(source.getStockOriginId());
        if (!source.getWareBinId().equals(line.getSourceWareBinId())
                || !Objects.equals(source.getPalletNo(), line.getSourcePalletNo())) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "来源位置已变动");
        }
        if (source.getWareBinId().equals(target.getWareBinId()) && Objects.equals(source.getPalletNo(), line.getTargetPalletNo())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "移仓需变更库位或托盘");
        }
        if (line.getTargetPalletNo() != null && StrUtil.isBlank(line.getTargetPalletNo())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "托盘号不能只含空白字符");
        }
        if (!Boolean.TRUE.equals(target.getEnabled()) || !Boolean.TRUE.equals(zone.getEnabled())
                || !Boolean.TRUE.equals(original.getEnabled())
                || !Boolean.TRUE.equals(space.getZones().get(original.getWareZoneId()).getEnabled())) {
            throw new BusinessException(ResultCode.RESOURCE_DISABLED, "移仓库区或库位已停用");
        }
        if (origin == null || !head.getWarehouseId().equals(origin.getWarehouseId()) || origin.getBonded() == null
                || zone.getWareZoneMode() != (origin.getBonded() ? WareZoneModeEnum.BONDED : WareZoneModeEnum.GENERAL)) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "目标库区与库存监管属性不符");
        }
        checkZone(head.getLocnerMoveType(), source.getQcStatus(),
                space.getZones().get(original.getWareZoneId()).getWareZoneType(), zone.getWareZoneType());
    }

    static void checkZone(LocnerMoveTypeEnum type, QcStatusEnum quality, WareZoneTypeEnum from, WareZoneTypeEnum to) {
        if (type == LocnerMoveTypeEnum.QUARANTINE && to != WareZoneTypeEnum.QUARANTINE
                || type == LocnerMoveTypeEnum.RELEASE && (from != WareZoneTypeEnum.QUARANTINE || to == WareZoneTypeEnum.QUARANTINE)
                || type == LocnerMoveTypeEnum.REPLENISHMENT && to != WareZoneTypeEnum.PICKING) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "库区类型与移仓类型不符");
        }
        boolean allowed = to == WareZoneTypeEnum.QUARANTINE
                || quality == QcStatusEnum.NORMAL && (to == WareZoneTypeEnum.STORAGE || to == WareZoneTypeEnum.PICKING)
                || quality == QcStatusEnum.DEFECTIVE && to == WareZoneTypeEnum.DEFECTIVE;
        if (!allowed) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "目标库区不允许存放当前品质");
        }
    }

    void reserve(LocnerMove head, StockEvent event, List<LocnerMoveItem> rows) {
        var targets = rows.stream().map(LocnerMoveItem::getTargetWareBinId).collect(Collectors.toSet());
        var context = load(head.getWarehouseId(), rows.stream().map(LocnerMoveItem::getStockItemId).toList(), targets);
        for (var line : rows) {
            plan(head, context, line);
        }
        validatePallets(head.getWarehouseId(), rows);
        int lineNo = 0;
        for (var line : rows) {
            stockLedger.lock(event, ++lineNo, context.getStocks().get(line.getStockItemId()),
                    line.getPlanQty(), line.getLocnerMoveItemId());
            line.setLocnerMoveStatus(LocnerMoveStatusEnum.AUDITED);
            MoveFrozenStocks.updated(locnerMoveItemService.updateById(line));
        }
        stockCapacity.load(head.getWarehouseId(), targets, true);
        head.setLocnerMoveStatus(LocnerMoveStatusEnum.AUDITED);
        totals(head, rows);
    }

    /** 计划审核及即时移仓都要尊重实物托盘位置和已预留的目标托位。 */
    private void validatePallets(String warehouseId, List<LocnerMoveItem> rows) {
        var pallets = new HashMap<String, String>();
        for (var line : rows) {
            String pallet = line.getTargetPalletNo();
            if (pallet != null && !line.getTargetWareBinId().equals(pallets.computeIfAbsent(pallet, p -> line.getTargetWareBinId()))) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "同一托盘不能规划至多个目标库位");
            }
        }
        if (pallets.isEmpty()) {
            return;
        }
        var byStock = rows.stream().collect(Collectors.toMap(LocnerMoveItem::getStockItemId, Function.identity()));
        var current = stockItemService.list(Wrappers.<StockItem>lambdaQuery().eq(StockItem::getWarehouseId, warehouseId)
                .in(StockItem::getPalletNo, pallets.keySet()).gt(StockItem::getStockQty, BigDecimal.ZERO));
        for (var stock : current) {
            var line = byStock.get(stock.getStockItemId());
            if (!stock.getWareBinId().equals(pallets.get(stock.getPalletNo()))
                    && (line == null || line.getPlanQty().compareTo(stock.getStockQty()) != 0)) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "原托盘还有库存，请整托移仓、换托或散放");
            }
        }
        var active = locnerMoveService.list(Wrappers.<LocnerMove>lambdaQuery().select(LocnerMove::getLocnerMoveId)
                .eq(LocnerMove::getWarehouseId, warehouseId)
                .in(LocnerMove::getLocnerMoveStatus, LocnerMoveStatusEnum.AUDITED, LocnerMoveStatusEnum.MOVING));
        if (!active.isEmpty()) {
            var pending = locnerMoveItemService.list(Wrappers.<LocnerMoveItem>lambdaQuery()
                    .in(LocnerMoveItem::getLocnerMoveId, active.stream().map(LocnerMove::getLocnerMoveId).toList())
                    .in(LocnerMoveItem::getLocnerMoveStatus, LocnerMoveStatusEnum.AUDITED, LocnerMoveStatusEnum.MOVING)
                    .in(LocnerMoveItem::getTargetPalletNo, pallets.keySet()));
            if (pending.stream().anyMatch(p -> !p.getTargetWareBinId().equals(pallets.get(p.getTargetPalletNo())))) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "该托盘已在其他库位预留");
            }
        }
    }

    void execute(LocnerMove head, StockEvent event, List<LocnerMoveItem> rows, Map<String, BigDecimal> amounts) {
        var chosen = rows.stream().filter(line -> amounts.containsKey(line.getLocnerMoveItemId())).toList();
        if (chosen.size() != amounts.size()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "执行明细必须属于当前移仓单");
        }
        var targets = chosen.stream().map(LocnerMoveItem::getTargetWareBinId).collect(Collectors.toSet());
        var context = load(head.getWarehouseId(), chosen.stream().map(LocnerMoveItem::getStockItemId).toList(), targets);
        if (head.getInstant()) {
            validatePallets(head.getWarehouseId(), chosen);
        }
        int pair = 0;
        for (var line : chosen) {
            var source = context.getStocks().get(line.getStockItemId());
            validatePosition(head, context, line, source);
            BigDecimal qty = amounts.get(line.getLocnerMoveItemId());
            MoveFrozenStocks.checkAmount(qty, line.getPlanQty().subtract(line.getMoveQty()), context.getSpace().precision(source));
            if (head.getInstant()) {
                MoveFrozenStocks.checkAmount(qty, MoveFrozenStocks.free(source), context.getSpace().precision(source));
            }
            var part = StockMeasure.remaining(source).take(qty);
            var target = locnerMoveItemConvert.toTarget(source);
            target.setWareBinId(line.getTargetWareBinId());
            target.setWareZoneId(context.getSpace().getBins().get(line.getTargetWareBinId()).getWareZoneId());
            target.setPalletNo(line.getTargetPalletNo());
            target.setStockQty(qty);
            target.setStockPiece(part.getPiece());
            target.setStockArea(part.getArea());
            target.setStockVolume(part.getVolume());
            target.setStockNetWeight(part.getNet());
            target.setStockGrossWeight(part.getGross());
            stockLedger.move(event, ++pair, source, target, line.getLocnerMoveItemId(), !head.getInstant());
            advance(line, part);
            line.setMoveId(event.getOperatorId());
            line.setMoveTime(event.getEventTime());
            MoveFrozenStocks.updated(locnerMoveItemService.updateById(line));
        }
        stockCapacity.load(head.getWarehouseId(), targets, true);
        head.setLocnerMoveStatus(rows.stream().allMatch(l -> l.getLocnerMoveStatus() == LocnerMoveStatusEnum.COMPLETED)
                ? LocnerMoveStatusEnum.COMPLETED : LocnerMoveStatusEnum.MOVING);
        totals(head, rows);
    }

    static void advance(LocnerMoveItem line, StockMeasure part) {
        line.setMoveQty(line.getMoveQty().add(part.getQty()));
        line.setMovePiece(add(line.getMovePiece(), part.getPiece()));
        line.setMoveArea(add(line.getMoveArea(), part.getArea()));
        line.setMoveVolume(add(line.getMoveVolume(), part.getVolume()));
        line.setMoveGrossWeight(add(line.getMoveGrossWeight(), part.getGross()));
        line.setMoveNetWeight(add(line.getMoveNetWeight(), part.getNet()));
        line.setLocnerMoveStatus(line.getMoveQty().compareTo(line.getPlanQty()) == 0
                ? LocnerMoveStatusEnum.COMPLETED : LocnerMoveStatusEnum.MOVING);
    }

    private static BigDecimal add(BigDecimal original, BigDecimal delta) {
        return original == null || delta == null ? delta : original.add(delta);
    }

    private void totals(LocnerMove head, List<LocnerMoveItem> rows) {
        head.setPlanQty(MoveFrozenStocks.sum(head.getQtyUnit(), rows, LocnerMoveItem::getPlanQty));
        head.setPlanPiece(MoveFrozenStocks.sum(head.getPieceUnit(), rows, LocnerMoveItem::getPlanPiece));
        head.setPlanVolume(MoveFrozenStocks.sum(head.getVolumeUnit(), rows, LocnerMoveItem::getPlanVolume));
        head.setPlanNetWeight(MoveFrozenStocks.sum(head.getWeightUnit(), rows, LocnerMoveItem::getPlanNetWeight));
        head.setPlanGrossWeight(MoveFrozenStocks.sum(head.getWeightUnit(), rows, LocnerMoveItem::getPlanGrossWeight));
        head.setMoveQty(MoveFrozenStocks.sum(head.getQtyUnit(), rows, LocnerMoveItem::getMoveQty));
        head.setMovePiece(MoveFrozenStocks.sum(head.getPieceUnit(), rows, LocnerMoveItem::getMovePiece));
        head.setMoveVolume(MoveFrozenStocks.sum(head.getVolumeUnit(), rows, LocnerMoveItem::getMoveVolume));
        head.setMoveNetWeight(MoveFrozenStocks.sum(head.getWeightUnit(), rows, LocnerMoveItem::getMoveNetWeight));
        head.setMoveGrossWeight(MoveFrozenStocks.sum(head.getWeightUnit(), rows, LocnerMoveItem::getMoveGrossWeight));
    }
}
