package com.joeableframework.ecwms.modules.locner.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocnerMoveStatusEnum;
import com.joeableframework.ecwms.common.enums.StockChangeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.locner.convert.LocnerMoveConvert;
import com.joeableframework.ecwms.modules.locner.convert.LocnerMoveItemConvert;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveAuditParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveCancelParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveCreateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveExecuteParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveInstantParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MovePageQuery;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MovePlanParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveUpdateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.MoveDetail;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.MoveItemRow;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMove;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMoveItem;
import com.joeableframework.ecwms.modules.locner.facade.ILocnerMoveFacade;
import com.joeableframework.ecwms.modules.locner.service.ILocnerMoveItemService;
import com.joeableframework.ecwms.modules.locner.service.ILocnerMoveService;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEventItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.service.IStockEventItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.StockLedger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LocnerMoveFacade implements ILocnerMoveFacade {

    private final BaseAccess access;
    private final CountGuard countGuard;
    private final MoveFrozenStocks moveFrozenStocks;
    private final MoveWork moveWork;
    private final StockLedger stockLedger;
    private final IStockEventItemService stockEventItemService;
    private final IStockItemService stockItemService;
    private final ILocnerMoveService locnerMoveService;
    private final ILocnerMoveItemService locnerMoveItemService;
    private final LocnerMoveConvert locnerMoveConvert;
    private final LocnerMoveItemConvert locnerMoveItemConvert;

    @Override
    public R<PageResult<MoveDetail>> doPageGrid(MovePageQuery query) {
        countGuard.checkRead(query.getWarehouseId());
        if (query.getWarehouseId() != null) {
            access.visibleWarehouse(query.getWarehouseId());
        }
        var page = locnerMoveService.listPage(query);
        var names = moveFrozenStocks.warehouses(page.getItems().stream().map(LocnerMove::getWarehouseId).distinct().toList());
        var rows = page.getItems().stream().map(locnerMoveConvert::toDetail).toList();
        rows.forEach(row -> row.setWarehouseName(names.get(row.getWarehouseId())));
        access.fillAudit(rows);
        return R.ok(new PageResult<>(rows, page.getTotal()));
    }

    @Override
    public R<MoveDetail> doGetById(String warehouseId, String locnerMoveId) {
        countGuard.checkRead(warehouseId);
        var warehouse = access.visibleWarehouse(warehouseId);
        var header = visible(warehouseId, locnerMoveId);
        var detail = locnerMoveConvert.toDetail(header);
        detail.setWarehouseName(warehouse.getWarehouseName());
        access.fillAudit(List.of(detail));
        var rows = moveWork.items(locnerMoveId);
        var sources = moveFrozenStocks.describe(warehouseId, rows.stream().map(LocnerMoveItem::getStockItemId).toList());
        detail.setItems(rows.stream().map(line -> {
            var stock = sources.getStocks().get(line.getStockItemId());
            var row = locnerMoveItemConvert.toRow(line, stock, sources.getOrigins().get(stock.getStockOriginId()),
                    sources.getShippers().get(stock.getShipperId()));
            row.setFreeQty(MoveFrozenStocks.free(stock));
            return row;
        }).toList());
        if (header.getLocnerMoveStatus() == LocnerMoveStatusEnum.COMPLETED
                && access.hasPermission("Ecwms:Locner:Move:Create")) {
            detail.setReverseItems(reverseItems(warehouseId, rows, sources));
        }
        return R.ok(detail);
    }

    /** 按每次实际转入的库存主键回查，可用量为零的行不能再次反向移仓。 */
    private List<MoveItemRow> reverseItems(String warehouseId, List<LocnerMoveItem> rows, MoveFrozenStocks.Sources sources) {
        var byLine = rows.stream().collect(Collectors.toMap(LocnerMoveItem::getLocnerMoveItemId, Function.identity()));
        var entries = stockEventItemService.list(Wrappers.<StockEventItem>lambdaQuery()
                .eq(StockEventItem::getChangeType, StockChangeEnum.PLACE).in(StockEventItem::getBizItemId, byLine.keySet()));
        var byStock = stockItemService.listByIds(entries.stream().map(StockEventItem::getStockItemId).toList())
                .stream().collect(Collectors.toMap(StockItem::getStockItemId, Function.identity()));
        var result = new ArrayList<MoveItemRow>();
        for (var entry : entries) {
            var stock = byStock.get(entry.getStockItemId());
            if (stock == null || !warehouseId.equals(stock.getWarehouseId()) || MoveFrozenStocks.free(stock).signum() <= 0) {
                continue;
            }
            access.requireVisible(stock.getSysOrgCode(), stock.getCreateId());
            var original = byLine.get(entry.getBizItemId());
            var reverse = locnerMoveItemConvert.toEntity(stock);
            reverse.setSourceWareBinCode(original.getTargetWareBinCode());
            reverse.setTargetWareBinId(original.getSourceWareBinId());
            reverse.setTargetWareBinCode(original.getSourceWareBinCode());
            reverse.setTargetPalletNo(original.getSourcePalletNo());
            reverse.setPlanQty(MoveFrozenStocks.free(stock).min(entry.getDeltaQty()));
            reverse.setMoveQty(BigDecimal.ZERO);
            reverse.setCancelQty(BigDecimal.ZERO);
            var row = locnerMoveItemConvert.toRow(reverse, stock, sources.getOrigins().get(stock.getStockOriginId()),
                    sources.getShippers().get(stock.getShipperId()));
            row.setFreeQty(reverse.getPlanQty());
            result.add(row);
        }
        return result;
    }

    private LocnerMove visible(String warehouseId, String moveId) {
        var header = locnerMoveService.getOptById(moveId).filter(h -> warehouseId.equals(h.getWarehouseId()))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "移仓单不存在"));
        access.requireVisible(header.getSysOrgCode(), header.getCreateId());
        return header;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doCreate(MoveCreateParam param) {
        var warehouse = moveFrozenStocks.lockWarehouse(param.getWarehouseId());
        var header = locnerMoveConvert.toEntity(param);
        create(warehouse, header, param.getItems(), false);
        return R.ok(header.getLocnerMoveId());
    }

    private List<LocnerMoveItem> create(Warehouse warehouse, LocnerMove header, List<MovePlanParam> plans, boolean instant) {
        header.setSysOrgCode(warehouse.getSysOrgCode());
        header.setLocnerMoveNo(locnerMoveService.getNextNumber(warehouse.getWarehouseCode(), warehouse.getTimeZone()));
        header.setLocnerMoveStatus(LocnerMoveStatusEnum.DRAFT);
        header.setInstant(instant);
        var lines = moveWork.prepare(header, plans);
        MoveFrozenStocks.saved(locnerMoveService.save(header));
        moveWork.saveLines(header.getLocnerMoveId(), lines);
        return lines;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doUpdateById(MoveUpdateParam param) {
        moveFrozenStocks.lockWarehouse(param.getWarehouseId());
        var header = visible(param.getWarehouseId(), param.getLocnerMoveId());
        requireDraft(header, param.getVersion());
        locnerMoveConvert.toEntity(param, header);
        var lines = moveWork.prepare(header, param.getItems());
        MoveFrozenStocks.updated(locnerMoveService.updateById(header));
        for (var row : moveWork.items(header.getLocnerMoveId())) {
            MoveFrozenStocks.updated(locnerMoveItemService.deleteById(row.getLocnerMoveItemId()));
        }
        moveWork.saveLines(header.getLocnerMoveId(), lines);
        return R.ok(header.getLocnerMoveId());
    }

    private void requireDraft(LocnerMove header, Long version) {
        MoveFrozenStocks.version(version, header.getVersion());
        if (header.getLocnerMoveStatus() != LocnerMoveStatusEnum.DRAFT) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "请选择暂存移仓单");
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doAuditById(MoveAuditParam param) {
        moveFrozenStocks.lockWarehouse(param.getWarehouseId());
        var header = visible(param.getWarehouseId(), param.getLocnerMoveId());
        String key = "LOCK/" + param.getLocnerMoveId() + "/" + param.getEventKey();
        if (stockLedger.find(key, param) != null) {
            return R.ok(header.getLocnerMoveNo());
        }
        requireDraft(header, param.getVersion());
        var event = event(header, key, param);
        moveWork.reserve(header, event, moveWork.items(header.getLocnerMoveId()));
        header.setAuditId(event.getOperatorId());
        header.setAuditTime(event.getEventTime());
        MoveFrozenStocks.updated(locnerMoveService.updateById(header));
        return R.ok(header.getLocnerMoveNo());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doInstant(MoveInstantParam param) {
        var warehouse = moveFrozenStocks.lockWarehouse(param.getWarehouseId());
        String key = "INSTANT/" + param.getWarehouseId() + "/" + param.getEventKey();
        var previous = stockLedger.find(key, param);
        if (previous != null) {
            return R.ok(visible(warehouse.getWarehouseId(), previous.getBizId()).getLocnerMoveNo());
        }
        var header = locnerMoveConvert.toEntity(param);
        var rows = create(warehouse, header, param.getItems(), true);
        var event = event(header, key, param);
        header.setAuditId(event.getOperatorId());
        header.setAuditTime(event.getEventTime());
        var amounts = rows.stream().collect(Collectors.toMap(LocnerMoveItem::getLocnerMoveItemId, LocnerMoveItem::getPlanQty));
        moveWork.execute(header, event, rows, amounts);
        MoveFrozenStocks.updated(locnerMoveService.updateById(header));
        return R.ok(header.getLocnerMoveNo());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doExecute(MoveExecuteParam param) {
        moveFrozenStocks.lockWarehouse(param.getWarehouseId());
        var header = visible(param.getWarehouseId(), param.getLocnerMoveId());
        String key = "MOVE/" + param.getLocnerMoveId() + "/" + param.getEventKey();
        if (stockLedger.find(key, param) != null) {
            return R.ok(header.getLocnerMoveNo());
        }
        MoveFrozenStocks.version(param.getVersion(), header.getVersion());
        if (header.getLocnerMoveStatus() != LocnerMoveStatusEnum.AUDITED
                && header.getLocnerMoveStatus() != LocnerMoveStatusEnum.MOVING) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "请选择已审核或部分执行的移仓单");
        }
        var rows = moveWork.items(header.getLocnerMoveId());
        var targets = rows.stream().collect(Collectors.toMap(LocnerMoveItem::getLocnerMoveItemId, LocnerMoveItem::getTargetWareBinId));
        var amounts = new HashMap<String, BigDecimal>();
        for (var item : param.getItems()) {
            if (!item.getTargetWareBinId().equals(targets.get(item.getLocnerMoveItemId()))
                    || amounts.put(item.getLocnerMoveItemId(), item.getMoveQty()) != null) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "执行明细重复或目标库位与计划不符");
            }
        }
        moveWork.execute(header, event(header, key, param), rows, amounts);
        MoveFrozenStocks.updated(locnerMoveService.updateById(header));
        return R.ok(header.getLocnerMoveNo());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doCancel(MoveCancelParam param) {
        moveFrozenStocks.lockWarehouse(param.getWarehouseId());
        var header = visible(param.getWarehouseId(), param.getLocnerMoveId());
        String key = "UNLOCK/" + header.getLocnerMoveId() + "/" + param.getEventKey();
        if (stockLedger.find(key, param) != null) {
            return R.ok(header.getLocnerMoveNo());
        }
        MoveFrozenStocks.version(param.getVersion(), header.getVersion());
        if (header.getLocnerMoveStatus() == LocnerMoveStatusEnum.COMPLETED
                || header.getLocnerMoveStatus() == LocnerMoveStatusEnum.VOID) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "移仓单已完成或已作废");
        }
        var open = moveWork.items(header.getLocnerMoveId()).stream()
                .filter(r -> r.getLocnerMoveStatus() != LocnerMoveStatusEnum.COMPLETED).toList();
        if (header.getLocnerMoveStatus() != LocnerMoveStatusEnum.DRAFT) {
            var stocks = moveFrozenStocks.load(header.getWarehouseId(), open.stream().map(LocnerMoveItem::getStockItemId).toList(), true);
            var event = event(header, key, param);
            int index = 0;
            for (var row : open) {
                countGuard.checkWrite(header.getWarehouseId(), row.getTargetWareBinId());
                stockLedger.unlock(event, ++index, stocks.get(row.getStockItemId()), row.getLocnerMoveItemId());
            }
        }
        for (var row : open) {
            row.setCancelQty(row.getPlanQty().subtract(row.getMoveQty()));
            row.setLocnerMoveStatus(row.getMoveQty().signum() == 0
                    ? LocnerMoveStatusEnum.VOID : LocnerMoveStatusEnum.COMPLETED);
            MoveFrozenStocks.updated(locnerMoveItemService.updateById(row));
        }
        header.setCancelReason(param.getReason());
        header.setLocnerMoveStatus(header.getLocnerMoveStatus() == LocnerMoveStatusEnum.MOVING
                ? LocnerMoveStatusEnum.COMPLETED : LocnerMoveStatusEnum.VOID);
        MoveFrozenStocks.updated(locnerMoveService.updateById(header));
        return R.ok(header.getLocnerMoveNo());
    }

    private StockEvent event(LocnerMove header, String key, Object request) {
        return stockLedger.begin(key, request, header.getWarehouseId(), header.getSysOrgCode(),
                "w_locner_move", header.getLocnerMoveId(), header.getLocnerMoveNo());
    }
}
