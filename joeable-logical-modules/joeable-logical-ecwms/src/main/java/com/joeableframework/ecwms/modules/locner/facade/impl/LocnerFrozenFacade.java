package com.joeableframework.ecwms.modules.locner.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocnerFrozenStatusEnum;
import com.joeableframework.ecwms.common.enums.LocnerFrozenTypeEnum;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.locner.convert.LocnerFrozenConvert;
import com.joeableframework.ecwms.modules.locner.convert.LocnerFrozenItemConvert;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.FrozenCreateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.FrozenItemParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.FrozenPageQuery;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.FrozenReleaseParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.FrozenDetail;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerFrozen;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerFrozenItem;
import com.joeableframework.ecwms.modules.locner.facade.ILocnerFrozenFacade;
import com.joeableframework.ecwms.modules.locner.service.ILocnerFrozenService;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.service.StockLedger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LocnerFrozenFacade implements ILocnerFrozenFacade {

    private final BaseAccess access;
    private final CountGuard countGuard;
    private final MoveFrozenStocks moveFrozenStocks;
    private final FrozenWork frozenWork;
    private final StockLedger stockLedger;
    private final ILocnerFrozenService locnerFrozenService;
    private final LocnerFrozenConvert locnerFrozenConvert;
    private final LocnerFrozenItemConvert locnerFrozenItemConvert;

    @Override
    public R<PageResult<FrozenDetail>> doPageGrid(FrozenPageQuery query) {
        countGuard.checkRead(query.getWarehouseId());
        if (query.getWarehouseId() != null) {
            access.visibleWarehouse(query.getWarehouseId());
        }
        var page = locnerFrozenService.listPage(query);
        var names = moveFrozenStocks.warehouses(page.getItems().stream().map(LocnerFrozen::getWarehouseId).distinct().toList());
        var rows = page.getItems().stream().map(locnerFrozenConvert::toDetail).toList();
        rows.forEach(row -> row.setWarehouseName(names.get(row.getWarehouseId())));
        access.fillAudit(rows);
        return R.ok(new PageResult<>(rows, page.getTotal()));
    }

    @Override
    public R<FrozenDetail> doGetById(String warehouseId, String locnerFrozenId) {
        countGuard.checkRead(warehouseId);
        var warehouse = access.visibleWarehouse(warehouseId);
        var header = visible(warehouseId, locnerFrozenId);
        var detail = locnerFrozenConvert.toDetail(header);
        detail.setWarehouseName(warehouse.getWarehouseName());
        access.fillAudit(List.of(detail));
        var rows = frozenWork.items(locnerFrozenId);
        var sources = moveFrozenStocks.describe(warehouseId, rows.stream().map(LocnerFrozenItem::getStockItemId).toList());
        detail.setItems(rows.stream().map(line -> {
            var stock = sources.getStocks().get(line.getStockItemId());
            return locnerFrozenItemConvert.toRow(line, stock, sources.getOrigins().get(stock.getStockOriginId()),
                    sources.getShippers().get(stock.getShipperId()));
        }).toList());
        return R.ok(detail);
    }

    private LocnerFrozen visible(String warehouseId, String frozenId) {
        var header = locnerFrozenService.getOptById(frozenId).filter(h -> warehouseId.equals(h.getWarehouseId()))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "冻结单不存在"));
        access.requireVisible(header.getSysOrgCode(), header.getCreateId());
        return header;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doFreeze(FrozenCreateParam param) {
        if (param.getLocnerFrozenType() == LocnerFrozenTypeEnum.COUNT) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "盘点专属冻结由盘点单生成");
        }
        var warehouse = moveFrozenStocks.lockWarehouse(param.getWarehouseId());
        String key = "FREEZE/" + warehouse.getWarehouseId() + "/" + param.getEventKey();
        var previous = stockLedger.find(key, param);
        if (previous != null) {
            return R.ok(visible(warehouse.getWarehouseId(), previous.getBizId()).getLocnerFrozenNo());
        }
        var stocks = moveFrozenStocks.load(warehouse.getWarehouseId(),
                param.getItems().stream().map(FrozenItemParam::getStockItemId).toList(), true);
        var amounts = new LinkedHashMap<String, BigDecimal>();
        for (var item : param.getItems()) {
            var stock = stocks.get(item.getStockItemId());
            MoveFrozenStocks.version(item.getVersion(), stock.getVersion());
            amounts.put(item.getStockItemId(), item.getFrozenQty());
        }
        stocks.values().stream().map(StockItem::getEntrusterId).distinct()
                .forEach(id -> access.requireService(warehouse.getWarehouseId(), id));
        var header = locnerFrozenConvert.toEntity(param);
        frozenWork.freeze(warehouse, header, amounts.keySet().stream().map(stocks::get).toList(), amounts, key, param);
        return R.ok(header.getLocnerFrozenNo());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doUnfreeze(FrozenReleaseParam param) {
        moveFrozenStocks.lockWarehouse(param.getWarehouseId());
        var header = visible(param.getWarehouseId(), param.getLocnerFrozenId());
        String key = "UNFREEZE/" + header.getLocnerFrozenId() + "/" + param.getEventKey();
        if (stockLedger.find(key, param) != null) {
            return R.ok(header.getLocnerFrozenNo());
        }
        MoveFrozenStocks.version(param.getVersion(), header.getVersion());
        if (header.getLocnerFrozenType() == LocnerFrozenTypeEnum.COUNT
                || header.getLocnerFrozenStatus() != LocnerFrozenStatusEnum.FROZEN
                && header.getLocnerFrozenStatus() != LocnerFrozenStatusEnum.RELEASING) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "当前冻结单不能手工解冻");
        }
        var rows = frozenWork.items(header.getLocnerFrozenId());
        var amounts = new HashMap<String, BigDecimal>();
        for (var item : param.getItems()) {
            if (amounts.put(item.getLocnerFrozenItemId(), item.getUnfrozenQty()) != null) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "解冻明细重复");
            }
        }
        var ids = rows.stream().filter(r -> amounts.containsKey(r.getLocnerFrozenItemId()))
                .map(LocnerFrozenItem::getStockItemId).toList();
        if (ids.size() != amounts.size()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "解冻明细必须属于原冻结单");
        }
        var stocks = moveFrozenStocks.load(param.getWarehouseId(), ids, true);
        frozenWork.release(header, rows, stocks, amounts, param.getReason(), key, param);
        return R.ok(header.getLocnerFrozenNo());
    }
}
