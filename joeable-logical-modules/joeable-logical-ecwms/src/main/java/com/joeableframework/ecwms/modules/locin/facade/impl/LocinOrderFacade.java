package com.joeableframework.ecwms.modules.locin.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.ExtFieldConfigRow;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.locin.convert.LocinOrderConvert;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderActionParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderAuditParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderCreateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderPageQuery;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderUpdateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinProductQuery;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinOrderDetail;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinProduct;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrder;
import com.joeableframework.ecwms.modules.locin.facade.ILocinOrderFacade;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobService;
import com.joeableframework.ecwms.modules.locin.service.ILocinOrderService;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LocinOrderFacade implements ILocinOrderFacade {

    private final BaseAccess access;
    private final InboundCatalog catalog;
    private final InboundAttributes attributes;
    private final LocinOrderLines lines;
    private final LocinOrderConvert locinOrderConvert;
    private final ILocinOrderService locinOrderService;
    private final ILocinJobService locinJobService;

    @Override
    public R<PageResult<LocinOrderDetail>> doPageGrid(LocinOrderPageQuery query) {
        var page = locinOrderService.listPage(query);
        return R.ok(new PageResult<>(lines.rows(page.getItems(), false, false), page.getTotal()));
    }

    @Override
    public R<LocinOrderDetail> doGetById(String locinOrderId, boolean edit) {
        if (edit && !access.hasPermission("Ecwms:Locin:Order:UpdateById")
                && !access.hasPermission("Ecwms:Locin:Order:Create")) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return R.ok(lines.rows(List.of(visible(locinOrderId)), true, edit).getFirst());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doCreate(LocinOrderCreateParam param) {
        var warehouse = catalog.lockWarehouse(param.getWarehouseId());
        var order = locinOrderConvert.toEntity(param);
        check(order);
        order.setLocinOrderNo(locinOrderService.getNextNumber(warehouse.getWarehouseCode(), warehouse.getTimeZone()));
        order.setSysOrgCode(warehouse.getSysOrgCode());
        order.setLocinStatus(LocinStatusEnum.DRAFT);
        attributes.store(order.getEntrusterId(), null, param.getLocinExtJson(), order::setLocinExtJson);
        var items = lines.prepare(order, param.getItems());
        InboundChecks.saved(locinOrderService.save(order));
        lines.replace(order.getLocinOrderId(), items, false);
        return R.ok(order.getLocinOrderId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doUpdateById(LocinOrderUpdateParam param) {
        var order = lock(param.getLocinOrderId(), param.getVersion());
        InboundChecks.draft(order.getLocinStatus());
        requireUnreferenced(order.getLocinOrderId());
        if (!order.getWarehouseId().equals(param.getWarehouseId())
                || !order.getEntrusterId().equals(param.getEntrusterId())) {
            throw new BusinessException(ResultCode.IMMUTABLE_FIELD, "仓库和委托人不可变更");
        }
        locinOrderConvert.toEntity(param, order);
        check(order);
        attributes.store(order.getEntrusterId(), order.getLocinExtJson(), param.getLocinExtJson(), order::setLocinExtJson);
        var items = lines.prepare(order, param.getItems());
        InboundChecks.updated(locinOrderService.updateById(order));
        lines.replace(order.getLocinOrderId(), items, true);
        return R.ok(order.getLocinOrderId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doAuditById(LocinOrderAuditParam param) {
        var order = lock(param.getLocinOrderId(), param.getVersion());
        if (param.getAudit()) {
            InboundChecks.draft(order.getLocinStatus());
            check(order);
            var items = lines.list(order.getLocinOrderId());
            if (items.isEmpty()) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "订单缺少商品明细");
            }
            items.forEach(item -> lines.validate(item, true));
            order.setLocinStatus(LocinStatusEnum.AUDITED);
            order.setAuditId(SecurityUtil.requireLoginUser().getSysUserId());
            order.setAuditTime(LocalDateTime.now());
        } else {
            if (order.getLocinStatus() != LocinStatusEnum.AUDITED || locinJobService.exists(Wrappers.<LocinJob>lambdaQuery()
                    .eq(LocinJob::getLocinOrderId, order.getLocinOrderId())
                    .notIn(LocinJob::getLocinStatus, LocinStatusEnum.DRAFT, LocinStatusEnum.VOID))) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "请先撤销关联作业的审核");
            }
            order.setLocinStatus(LocinStatusEnum.DRAFT);
            order.setAuditId(null);
            order.setAuditTime(null);
        }
        InboundChecks.updated(locinOrderService.updateById(order));
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doVoid(LocinOrderActionParam param) {
        var order = lock(param.getLocinOrderId(), param.getVersion());
        if (order.getLocinStatus() != LocinStatusEnum.DRAFT && order.getLocinStatus() != LocinStatusEnum.AUDITED) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅未执行订单允许作废");
        }
        requireUnreferenced(order.getLocinOrderId());
        order.setLocinStatus(LocinStatusEnum.VOID);
        InboundChecks.updated(locinOrderService.updateById(order));
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doDeleteById(LocinOrderActionParam param) {
        var order = lock(param.getLocinOrderId(), param.getVersion());
        InboundChecks.draft(order.getLocinStatus());
        requireUnreferenced(order.getLocinOrderId());
        lines.remove(order.getLocinOrderId());
        InboundChecks.updated(locinOrderService.deleteById(order.getLocinOrderId()));
        return R.ok();
    }

    @Override
    public R<LocinOrderDetail> doAvailableItems(String locinOrderId) {
        var order = visible(locinOrderId);
        if (order.getLocinStatus() != LocinStatusEnum.AUDITED && order.getLocinStatus() != LocinStatusEnum.ASSIGNING) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "订单未审核或已无可下达数量");
        }
        access.requireService(order.getWarehouseId(), order.getEntrusterId());
        var row = lines.rows(List.of(order), true, true).getFirst();
        row.setItems(row.getItems().stream().filter(item -> item.getAvailableQty().signum() > 0).toList());
        return R.ok(row);
    }

    @Override
    public R<PageResult<BaseOption>> doOptions(LocinOrderPageQuery query) {
        query.setAssignable(true);
        var page = locinOrderService.listPage(query);
        var options = page.getItems().stream().map(order -> {
            var option = new BaseOption();
            option.setValue(order.getLocinOrderId());
            option.setLabel(order.getLocinOrderNo());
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

    private void check(LocinOrder order) {
        access.requireService(order.getWarehouseId(), order.getEntrusterId());
        catalog.requirePartner(order.getEntrusterId(), order.getSupplierId(), CustomerTypeEnum.SUPPLIER);
    }

    @Override
    public void doCheckPrint(String locinOrderId) {
        printable(locinOrderId);
    }

    @Override
    @Transactional(readOnly = true)
    public LocinOrderDetail doPrint(String locinOrderId) {
        return lines.rows(List.of(printable(locinOrderId)), true, false).getFirst();
    }

    private LocinOrder printable(String locinOrderId) {
        if (!access.hasPermission("Ecwms:Locin:Order:GetById") || !access.hasPermission("Ecwms:Locin:Order:Print")) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        var order = visible(locinOrderId);
        if (order.getLocinStatus() == null || order.getLocinStatus().getCode() < LocinStatusEnum.AUDITED.getCode()) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "只允许打印已审核及后续有效状态的入库订单");
        }
        return order;
    }

    private LocinOrder visible(String id) {
        var order = locinOrderService.getOptById(id).orElseThrow(InboundChecks::missing);
        access.requireVisible(order.getSysOrgCode(), order.getCreateId());
        return order;
    }

    private LocinOrder lock(String id, Long version) {
        catalog.lockWarehouse(visible(id).getWarehouseId());
        var order = locinOrderService.getByIdForUpdate(id).orElseThrow(InboundChecks::missing);
        InboundChecks.version(version, order.getVersion());
        return order;
    }

    private void requireUnreferenced(String id) {
        if (locinJobService.exists(Wrappers.<LocinJob>lambdaQuery().eq(LocinJob::getLocinOrderId, id)
                .ne(LocinJob::getLocinStatus, LocinStatusEnum.VOID))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "请先处理关联的入库作业");
        }
    }
}
