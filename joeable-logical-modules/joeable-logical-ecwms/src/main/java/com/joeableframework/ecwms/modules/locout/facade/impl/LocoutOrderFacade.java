package com.joeableframework.ecwms.modules.locout.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.common.enums.LocoutOrderStatusEnum;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.LocoutTypeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.ExtFieldConfigRow;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinProductQuery;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinProduct;
import com.joeableframework.ecwms.modules.locin.facade.impl.InboundCatalog;
import com.joeableframework.ecwms.modules.locout.convert.LocoutOrderConvert;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderActionParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderAuditParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderBatchParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderCreateParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderUpdateParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutOrderDetail;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutOrder;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutOrderFacade;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutOrderService;
import com.joeableframework.ecwms.modules.stock.service.StockCapacity;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LocoutOrderFacade implements ILocoutOrderFacade {

    private final BaseAccess access;
    private final InboundCatalog catalog;
    private final StockCapacity stockCapacity;
    private final OutboundAttributes attributes;
    private final LocoutOrderLines lines;
    private final LocoutOrderConvert locoutOrderConvert;
    private final ILocoutOrderService locoutOrderService;
    private final ILocoutJobService locoutJobService;

    @Override
    public R<PageResult<LocoutOrderDetail>> doPageGrid(LocoutOrderPageQuery query) {
        var page = locoutOrderService.listPage(query);
        return R.ok(new PageResult<>(lines.rows(page.getItems(), false, false), page.getTotal()));
    }

    @Override
    public R<LocoutOrderDetail> doGetById(String locoutOrderId, boolean edit) {
        if (edit && !access.hasPermission("Ecwms:Locout:Order:UpdateById")
                && !access.hasPermission("Ecwms:Locout:Order:Create")) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return R.ok(lines.rows(List.of(visible(locoutOrderId)), true, edit).getFirst());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doCreate(LocoutOrderCreateParam param) {
        var warehouse = stockCapacity.lockWarehouse(param.getWarehouseId());
        var order = locoutOrderConvert.toEntity(param);
        check(order);
        order.setLocoutOrderNo(locoutOrderService.getNextNumber(warehouse.getWarehouseCode(), warehouse.getTimeZone()));
        order.setSysOrgCode(warehouse.getSysOrgCode());
        order.setLocoutStatus(LocoutOrderStatusEnum.DRAFT);
        attributes.store(order.getEntrusterId(), null, param.getLocoutExtJson(), order::setLocoutExtJson);
        var items = lines.prepare(order, param.getItems());
        OutboundChecks.saved(locoutOrderService.save(order));
        lines.replace(order.getLocoutOrderId(), items, false);
        return R.ok(order.getLocoutOrderId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doUpdateById(LocoutOrderUpdateParam param) {
        var order = lock(param.getLocoutOrderId(), param.getVersion());
        if (order.getLocoutStatus() != LocoutOrderStatusEnum.DRAFT) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
        }
        requireUnreferenced(order.getLocoutOrderId());
        if (!order.getWarehouseId().equals(param.getWarehouseId())
                || !order.getEntrusterId().equals(param.getEntrusterId())) {
            throw new BusinessException(ResultCode.IMMUTABLE_FIELD, "仓库和委托人不可变更");
        }
        locoutOrderConvert.toEntity(param, order);
        check(order);
        attributes.store(order.getEntrusterId(), order.getLocoutExtJson(), param.getLocoutExtJson(), order::setLocoutExtJson);
        var items = lines.prepare(order, param.getItems());
        OutboundChecks.updated(locoutOrderService.updateById(order));
        lines.replace(order.getLocoutOrderId(), items, true);
        return R.ok(order.getLocoutOrderId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doAuditById(LocoutOrderAuditParam param) {
        var order = lock(param.getLocoutOrderId(), param.getVersion());
        if (param.getAudit()) {
            if (order.getLocoutStatus() != LocoutOrderStatusEnum.DRAFT) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
            }
            check(order);
            var items = lines.list(order.getLocoutOrderId());
            if (items.isEmpty()) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "订单缺少商品明细");
            }
            items.forEach(item -> lines.validate(item, true));
            order.setLocoutStatus(LocoutOrderStatusEnum.AUDITED);
            order.setAuditId(SecurityUtil.requireLoginUser().getSysUserId());
            order.setAuditTime(LocalDateTime.now());
        } else {
            if (order.getLocoutStatus() != LocoutOrderStatusEnum.AUDITED || locoutJobService.exists(Wrappers.<LocoutJob>lambdaQuery()
                    .eq(LocoutJob::getLocoutOrderId, order.getLocoutOrderId())
                    .notIn(LocoutJob::getLocoutStatus, LocoutStatusEnum.DRAFT, LocoutStatusEnum.VOID))) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "请先撤销关联作业的审核");
            }
            order.setLocoutStatus(LocoutOrderStatusEnum.DRAFT);
            order.setAuditId(null);
            order.setAuditTime(null);
        }
        lines.status(order.getLocoutOrderId(), order.getLocoutStatus());
        OutboundChecks.updated(locoutOrderService.updateById(order));
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doVoid(LocoutOrderActionParam param) {
        var order = lock(param.getLocoutOrderId(), param.getVersion());
        if (order.getLocoutStatus() != LocoutOrderStatusEnum.DRAFT && order.getLocoutStatus() != LocoutOrderStatusEnum.AUDITED) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅未执行订单允许作废");
        }
        requireUnreferenced(order.getLocoutOrderId());
        order.setLocoutStatus(LocoutOrderStatusEnum.VOID);
        lines.status(order.getLocoutOrderId(), LocoutOrderStatusEnum.VOID);
        OutboundChecks.updated(locoutOrderService.updateById(order));
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doDeleteById(LocoutOrderActionParam param) {
        var order = lock(param.getLocoutOrderId(), param.getVersion());
        if (order.getLocoutStatus() != LocoutOrderStatusEnum.DRAFT) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
        }
        requireUnreferenced(order.getLocoutOrderId());
        lines.remove(order.getLocoutOrderId());
        OutboundChecks.updated(locoutOrderService.deleteById(order.getLocoutOrderId()));
        return R.ok();
    }

    @Override
    public R<LocoutOrderDetail> doAvailableItems(String locoutOrderId) {
        var order = visible(locoutOrderId);
        if (order.getLocoutStatus() != LocoutOrderStatusEnum.AUDITED && order.getLocoutStatus() != LocoutOrderStatusEnum.ASSIGNING) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "订单未审核或已无可下达数量");
        }
        access.requireService(order.getWarehouseId(), order.getEntrusterId());
        var row = lines.rows(List.of(order), true, true).getFirst();
        row.setItems(row.getItems().stream().filter(item -> item.getAvailableQty().signum() > 0).toList());
        return R.ok(row);
    }

    @Override
    public R<PageResult<BaseOption>> doOptions(LocoutOrderPageQuery query) {
        query.setAssignable(true);
        var page = locoutOrderService.listPage(query);
        var options = page.getItems().stream().map(order -> {
            var option = new BaseOption();
            option.setValue(order.getLocoutOrderId());
            option.setLabel(order.getLocoutOrderNo());
            option.setEnabled(true);
            return option;
        }).toList();
        return R.ok(new PageResult<>(options, page.getTotal()));
    }

    @Override
    public R<PageResult<BaseOption>> doPartners(BaseOptionQuery query) {
        return R.ok(catalog.partners(query));
    }

    @Override
    public R<List<ExtFieldConfigRow>> doFields(String warehouseId, String entrusterId) {
        access.requireService(warehouseId, entrusterId);
        return R.ok(attributes.fields(entrusterId));
    }

    @Override
    public R<LocinProduct> doProduct(LocinProductQuery query) {
        return R.ok(catalog.product(query));
    }

    private void check(LocoutOrder order) {
        access.requireService(order.getWarehouseId(), order.getEntrusterId());
        catalog.requirePartner(order.getEntrusterId(), order.getCarrierId(), CustomerTypeEnum.CARRIER);
        access.requireCountry(order.getConsigneeCountryCode());
        if (order.getLocoutType() == LocoutTypeEnum.LOSS) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "盘亏由盘点业务处理");
        }
    }

    private LocoutOrder visible(String id) {
        var order = locoutOrderService.getOptById(id).orElseThrow(OutboundChecks::missing);
        access.requireVisible(order.getSysOrgCode(), order.getCreateId());
        return order;
    }

    private LocoutOrder lock(String id, Long version) {
        stockCapacity.lockWarehouse(visible(id).getWarehouseId());
        var order = locoutOrderService.getByIdForUpdate(id).orElseThrow(OutboundChecks::missing);
        OutboundChecks.version(version, order.getVersion());
        return order;
    }

    private void requireUnreferenced(String id) {
        if (locoutJobService.exists(Wrappers.<LocoutJob>lambdaQuery().eq(LocoutJob::getLocoutOrderId, id)
                .ne(LocoutJob::getLocoutStatus, LocoutStatusEnum.VOID))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "请先处理关联的出库作业");
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doBatchAudit(LocoutOrderBatchParam param) {
        for (var request : param.getItems()) {
            var audit = new LocoutOrderAuditParam();
            audit.setLocoutOrderId(request.getLocoutOrderId());
            audit.setVersion(request.getVersion());
            audit.setAudit(true);
            doAuditById(audit);
        }
        return R.ok();
    }
}
