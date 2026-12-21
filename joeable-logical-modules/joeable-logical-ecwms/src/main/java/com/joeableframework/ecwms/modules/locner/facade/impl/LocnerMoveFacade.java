package com.joeableframework.ecwms.modules.locner.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocnerMoveStatusEnum;
import com.joeableframework.ecwms.common.enums.StockChangeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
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
import com.joeableframework.ecwms.modules.locner.facade.support.LocnerMovePosting;
import com.joeableframework.ecwms.modules.locner.facade.support.LocnerStockSource;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.locner.service.ILocnerMoveItemService;
import com.joeableframework.ecwms.modules.locner.service.ILocnerMoveService;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEventItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import com.joeableframework.ecwms.modules.stock.service.IStockEventItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LocnerMoveFacade implements ILocnerMoveFacade {

    private final DataAccessScope dataAccessScope;
    private final AuditNameResolver auditNameResolver;
    private final LocnerCountGuard locnerCountGuard;
    private final LocnerStockSource locnerStockSource;
    private final IWarehouseService warehouseService;
    private final LocnerMovePosting locnerMovePosting;
    private final StockLedger stockLedger;
    private final IStockEventItemService stockEventItemService;
    private final IStockItemService stockItemService;
    private final ILocnerMoveService locnerMoveService;
    private final ILocnerMoveItemService locnerMoveItemService;
    private final LocnerMoveConvert locnerMoveConvert;
    private final LocnerMoveItemConvert locnerMoveItemConvert;

    @Override
    public R<PageResult<MoveDetail>> doPageGrid(MovePageQuery query) {
        locnerCountGuard.checkRead(query.getWarehouseId());
        if (query.getWarehouseId() != null) {
            dataAccessScope.visibleWarehouse(query.getWarehouseId());
        }
        var page = locnerMoveService.listPage(query);
        var names = warehouseService.listNamesByIds(page.getItems().stream().map(LocnerMove::getWarehouseId).distinct().toList());
        var rows = page.getItems().stream().map(locnerMoveConvert::toDetail).toList();
        rows.forEach(row -> row.setWarehouseName(names.get(row.getWarehouseId())));
        auditNameResolver.fillAudit(rows);
        return R.ok(new PageResult<>(rows, page.getTotal()));
    }

    @Override
    public R<MoveDetail> doGetById(String warehouseId, String locnerMoveId) {
        locnerCountGuard.checkRead(warehouseId);
        var warehouse = dataAccessScope.visibleWarehouse(warehouseId);
        var header = visible(warehouseId, locnerMoveId);
        var detail = locnerMoveConvert.toDetail(header);
        detail.setWarehouseName(warehouse.getWarehouseName());
        auditNameResolver.fillAudit(List.of(detail));
        var rows = locnerMoveItemService.listByMoveId(locnerMoveId);
        var sources = locnerStockSource.describe(warehouseId, rows.stream().map(LocnerMoveItem::getStockItemId).toList());
        detail.setItems(rows.stream().map(line -> {
            var stock = sources.getStocks().get(line.getStockItemId());
            var row = locnerMoveItemConvert.toRow(line, stock, sources.getOrigins().get(stock.getStockOriginId()),
                    sources.getShippers().get(stock.getShipperId()));
            row.setFreeQty(LocnerStockSource.free(stock));
            return row;
        }).toList());
        if (header.getLocnerMoveStatus() == LocnerMoveStatusEnum.COMPLETED
                && dataAccessScope.hasPermission("Ecwms:Locner:Move:Create")) {
            detail.setReverseItems(reverseItems(warehouseId, rows, sources));
        }
        return R.ok(detail);
    }

    /** 按每次实际转入的库存主键回查，可用量为零的行不能再次反向移仓。 */
    private List<MoveItemRow> reverseItems(String warehouseId, List<LocnerMoveItem> rows, LocnerStockSource.Sources sources) {
        var byLine = rows.stream().collect(Collectors.toMap(LocnerMoveItem::getLocnerMoveItemId, Function.identity()));
        var entries = stockEventItemService.list(Wrappers.<StockEventItem>lambdaQuery()
                .eq(StockEventItem::getChangeType, StockChangeEnum.PLACE).in(StockEventItem::getBizItemId, byLine.keySet()));
        var byStock = stockItemService.listByIds(entries.stream().map(StockEventItem::getStockItemId).toList())
                .stream().collect(Collectors.toMap(StockItem::getStockItemId, Function.identity()));
        var result = new ArrayList<MoveItemRow>();
        for (var entry : entries) {
            var stock = byStock.get(entry.getStockItemId());
            if (stock == null || !warehouseId.equals(stock.getWarehouseId()) || LocnerStockSource.free(stock).signum() <= 0) {
                continue;
            }
            dataAccessScope.requireVisible(stock.getSysOrgCode(), stock.getCreateId());
            var original = byLine.get(entry.getBizItemId());
            var reverse = locnerMoveItemConvert.toEntity(stock);
            reverse.setSourceWareBinCode(original.getTargetWareBinCode());
            reverse.setTargetWareBinId(original.getSourceWareBinId());
            reverse.setTargetWareBinCode(original.getSourceWareBinCode());
            reverse.setTargetPalletNo(original.getSourcePalletNo());
            reverse.setPlanQty(LocnerStockSource.free(stock).min(entry.getDeltaQty()));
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
        dataAccessScope.requireVisible(header.getSysOrgCode(), header.getCreateId());
        return header;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doCreate(MoveCreateParam param) {
        var warehouse = locnerStockSource.lockWarehouse(param.getWarehouseId());
        var header = locnerMoveConvert.toEntity(param);
        create(warehouse, header, param.getItems(), false);
        return R.ok(header.getLocnerMoveId());
    }

    private List<LocnerMoveItem> create(Warehouse warehouse, LocnerMove header, List<MovePlanParam> plans, boolean instant) {
        header.setSysOrgCode(warehouse.getSysOrgCode());
        header.setLocnerMoveNo(locnerMoveService.getNextNumber(warehouse.getWarehouseCode(), warehouse.getTimeZone()));
        header.setLocnerMoveStatus(LocnerMoveStatusEnum.DRAFT);
        header.setInstant(instant);
        var lines = locnerMovePosting.prepare(header, plans);
        if (!locnerMoveService.save(header)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        locnerMovePosting.saveLines(header.getLocnerMoveId(), lines);
        return lines;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doUpdateById(MoveUpdateParam param) {
        locnerStockSource.lockWarehouse(param.getWarehouseId());
        var header = visible(param.getWarehouseId(), param.getLocnerMoveId());
        requireDraft(header, param.getVersion());
        locnerMoveConvert.toEntity(param, header);
        var lines = locnerMovePosting.prepare(header, param.getItems());
        if (!locnerMoveService.updateById(header)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        for (var row : locnerMoveItemService.listByMoveId(header.getLocnerMoveId())) {
            if (!locnerMoveItemService.deleteById(row.getLocnerMoveItemId())) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
        locnerMovePosting.saveLines(header.getLocnerMoveId(), lines);
        return R.ok(header.getLocnerMoveId());
    }

    private void requireDraft(LocnerMove header, Long version) {
        if (!Objects.equals(version, header.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        if (header.getLocnerMoveStatus() != LocnerMoveStatusEnum.DRAFT) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "请选择暂存移仓单");
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doAuditById(MoveAuditParam param) {
        locnerStockSource.lockWarehouse(param.getWarehouseId());
        var header = visible(param.getWarehouseId(), param.getLocnerMoveId());
        String key = "LOCK/" + param.getLocnerMoveId() + "/" + param.getEventKey();
        if (stockLedger.find(key, param) != null) {
            return R.ok(header.getLocnerMoveNo());
        }
        requireDraft(header, param.getVersion());
        var event = event(header, key, param);
        locnerMovePosting.reserve(header, event, locnerMoveItemService.listByMoveId(header.getLocnerMoveId()));
        header.setAuditId(event.getOperatorId());
        header.setAuditTime(event.getEventTime());
        if (!locnerMoveService.updateById(header)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(header.getLocnerMoveNo());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doInstant(MoveInstantParam param) {
        var warehouse = locnerStockSource.lockWarehouse(param.getWarehouseId());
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
        locnerMovePosting.execute(header, event, rows, amounts);
        if (!locnerMoveService.updateById(header)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(header.getLocnerMoveNo());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doExecute(MoveExecuteParam param) {
        locnerStockSource.lockWarehouse(param.getWarehouseId());
        var header = visible(param.getWarehouseId(), param.getLocnerMoveId());
        String key = "MOVE/" + param.getLocnerMoveId() + "/" + param.getEventKey();
        if (stockLedger.find(key, param) != null) {
            return R.ok(header.getLocnerMoveNo());
        }
        if (!Objects.equals(param.getVersion(), header.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        if (header.getLocnerMoveStatus() != LocnerMoveStatusEnum.AUDITED
                && header.getLocnerMoveStatus() != LocnerMoveStatusEnum.MOVING) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "请选择已审核或部分执行的移仓单");
        }
        var rows = locnerMoveItemService.listByMoveId(header.getLocnerMoveId());
        var targets = rows.stream().collect(Collectors.toMap(LocnerMoveItem::getLocnerMoveItemId, LocnerMoveItem::getTargetWareBinId));
        var amounts = new HashMap<String, BigDecimal>();
        for (var item : param.getItems()) {
            if (!item.getTargetWareBinId().equals(targets.get(item.getLocnerMoveItemId()))
                    || amounts.put(item.getLocnerMoveItemId(), item.getMoveQty()) != null) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "执行明细重复或目标库位与计划不符");
            }
        }
        locnerMovePosting.execute(header, event(header, key, param), rows, amounts);
        if (!locnerMoveService.updateById(header)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(header.getLocnerMoveNo());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doCancel(MoveCancelParam param) {
        locnerStockSource.lockWarehouse(param.getWarehouseId());
        var header = visible(param.getWarehouseId(), param.getLocnerMoveId());
        String key = "UNLOCK/" + header.getLocnerMoveId() + "/" + param.getEventKey();
        if (stockLedger.find(key, param) != null) {
            return R.ok(header.getLocnerMoveNo());
        }
        if (!Objects.equals(param.getVersion(), header.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        if (header.getLocnerMoveStatus() == LocnerMoveStatusEnum.COMPLETED
                || header.getLocnerMoveStatus() == LocnerMoveStatusEnum.VOID) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "移仓单已完成或已作废");
        }
        var open = locnerMoveItemService.listByMoveId(header.getLocnerMoveId()).stream()
                .filter(r -> r.getLocnerMoveStatus() != LocnerMoveStatusEnum.COMPLETED).toList();
        if (header.getLocnerMoveStatus() != LocnerMoveStatusEnum.DRAFT) {
            var stocks = locnerStockSource.load(header.getWarehouseId(), open.stream().map(LocnerMoveItem::getStockItemId).toList(), true);
            var event = event(header, key, param);
            int index = 0;
            for (var row : open) {
                locnerCountGuard.checkWrite(header.getWarehouseId(), row.getTargetWareBinId());
                stockLedger.unlock(event, ++index, stocks.get(row.getStockItemId()), row.getLocnerMoveItemId());
            }
        }
        for (var row : open) {
            row.setCancelQty(row.getPlanQty().subtract(row.getMoveQty()));
            row.setLocnerMoveStatus(row.getMoveQty().signum() == 0
                    ? LocnerMoveStatusEnum.VOID : LocnerMoveStatusEnum.COMPLETED);
            if (!locnerMoveItemService.updateById(row)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
        header.setCancelReason(param.getReason());
        header.setLocnerMoveStatus(header.getLocnerMoveStatus() == LocnerMoveStatusEnum.MOVING
                ? LocnerMoveStatusEnum.COMPLETED : LocnerMoveStatusEnum.VOID);
        if (!locnerMoveService.updateById(header)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(header.getLocnerMoveNo());
    }

    private StockEvent event(LocnerMove header, String key, Object request) {
        return stockLedger.begin(key, request, header.getWarehouseId(), header.getSysOrgCode(),
                "w_locner_move", header.getLocnerMoveId(), header.getLocnerMoveNo());
    }
}
