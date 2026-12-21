package com.joeableframework.ecwms.modules.locin.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.catalog.PartnerCatalog;
import com.joeableframework.ecwms.modules.basedata.catalog.SkuCatalog;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuCatalogQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.ExtFieldConfigRow;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuCatalogDetail;
import com.joeableframework.ecwms.modules.locin.convert.LocinOrderConvert;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderActionParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderAuditParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderCreateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderPageQuery;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderUpdateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinOrderDetail;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrder;
import com.joeableframework.ecwms.modules.locin.facade.ILocinOrderFacade;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinCatalog;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinExtFields;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinOrderItemAssembler;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobService;
import com.joeableframework.ecwms.modules.locin.service.ILocinOrderItemService;
import com.joeableframework.ecwms.modules.locin.service.ILocinOrderService;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class LocinOrderFacade implements ILocinOrderFacade {

    private final DataAccessScope dataAccessScope;
    private final LocinCatalog locinCatalog;
    private final PartnerCatalog partnerCatalog;
    private final SkuCatalog skuCatalog;
    private final LocinExtFields locinExtFields;
    private final LocinOrderItemAssembler locinOrderItemAssembler;
    private final ILocinOrderItemService locinOrderItemService;
    private final LocinOrderConvert locinOrderConvert;
    private final ILocinOrderService locinOrderService;
    private final ILocinJobService locinJobService;

    @Override
    public R<PageResult<LocinOrderDetail>> doPageGrid(LocinOrderPageQuery query) {
        var page = locinOrderService.listPage(query);
        return R.ok(new PageResult<>(locinOrderItemAssembler.rows(page.getItems(), false, false), page.getTotal()));
    }

    @Override
    public R<LocinOrderDetail> doGetById(String locinOrderId, boolean edit) {
        if (edit && !dataAccessScope.hasPermission("Ecwms:Locin:Order:UpdateById")
                && !dataAccessScope.hasPermission("Ecwms:Locin:Order:Create")) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return R.ok(locinOrderItemAssembler.rows(List.of(visible(locinOrderId)), true, edit).getFirst());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doCreate(LocinOrderCreateParam param) {
        var warehouse = locinCatalog.lockWarehouse(param.getWarehouseId());
        var order = locinOrderConvert.toEntity(param);
        check(order);
        order.setLocinOrderNo(locinOrderService.getNextNumber(warehouse.getWarehouseCode(), warehouse.getTimeZone()));
        order.setSysOrgCode(warehouse.getSysOrgCode());
        order.setLocinStatus(LocinStatusEnum.DRAFT);
        locinExtFields.store(order.getEntrusterId(), null, param.getLocinExtJson(), order::setLocinExtJson);
        var items = locinOrderItemAssembler.prepare(order, param.getItems());
        if (!locinOrderService.save(order)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        locinOrderItemService.saveByOrderId(order.getLocinOrderId(), items, false);
        return R.ok(order.getLocinOrderId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doUpdateById(LocinOrderUpdateParam param) {
        var order = lock(param.getLocinOrderId(), param.getVersion());
        if (order.getLocinStatus() != LocinStatusEnum.DRAFT) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
        }
        requireUnreferenced(order.getLocinOrderId());
        if (!order.getWarehouseId().equals(param.getWarehouseId())
                || !order.getEntrusterId().equals(param.getEntrusterId())) {
            throw new BusinessException(ResultCode.IMMUTABLE_FIELD, "仓库和委托人不可变更");
        }
        locinOrderConvert.toEntity(param, order);
        check(order);
        locinExtFields.store(order.getEntrusterId(), order.getLocinExtJson(), param.getLocinExtJson(), order::setLocinExtJson);
        var items = locinOrderItemAssembler.prepare(order, param.getItems());
        if (!locinOrderService.updateById(order)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        locinOrderItemService.saveByOrderId(order.getLocinOrderId(), items, true);
        return R.ok(order.getLocinOrderId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doAuditById(LocinOrderAuditParam param) {
        var order = lock(param.getLocinOrderId(), param.getVersion());
        if (param.getAudit()) {
            if (order.getLocinStatus() != LocinStatusEnum.DRAFT) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
            }
            check(order);
            var items = locinOrderItemService.listByOrderIds(List.of(order.getLocinOrderId()));
            if (items.isEmpty()) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "订单缺少商品明细");
            }
            items.forEach(item -> locinOrderItemAssembler.validate(item, true));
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
        if (!locinOrderService.updateById(order)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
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
        if (!locinOrderService.updateById(order)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doDeleteById(LocinOrderActionParam param) {
        var order = lock(param.getLocinOrderId(), param.getVersion());
        if (order.getLocinStatus() != LocinStatusEnum.DRAFT) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
        }
        requireUnreferenced(order.getLocinOrderId());
        locinOrderItemService.deleteByOrderId(order.getLocinOrderId());
        if (!locinOrderService.deleteById(order.getLocinOrderId())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    @Override
    public R<LocinOrderDetail> doAvailableItems(String locinOrderId) {
        var order = visible(locinOrderId);
        if (order.getLocinStatus() != LocinStatusEnum.AUDITED && order.getLocinStatus() != LocinStatusEnum.ASSIGNING) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "订单未审核或已无可下达数量");
        }
        dataAccessScope.requireService(order.getWarehouseId(), order.getEntrusterId());
        var row = locinOrderItemAssembler.rows(List.of(order), true, true).getFirst();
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
        return R.ok(partnerCatalog.partners(query));
    }

    @Override
    public R<List<ExtFieldConfigRow>> doFields(String warehouseId, String entrusterId) {
        dataAccessScope.requireService(warehouseId, entrusterId);
        return R.ok(locinExtFields.fields(entrusterId));
    }

    @Override
    public R<SkuCatalogDetail> doProduct(SkuCatalogQuery query) {
        return R.ok(skuCatalog.product(query));
    }

    private void check(LocinOrder order) {
        dataAccessScope.requireService(order.getWarehouseId(), order.getEntrusterId());
        partnerCatalog.requirePartner(order.getEntrusterId(), order.getSupplierId(), CustomerTypeEnum.SUPPLIER);
    }

    @Override
    public void doCheckPrint(String locinOrderId) {
        printable(locinOrderId);
    }

    @Override
    @Transactional(readOnly = true)
    public LocinOrderDetail doPrint(String locinOrderId) {
        return locinOrderItemAssembler.rows(List.of(printable(locinOrderId)), true, false).getFirst();
    }

    private LocinOrder printable(String locinOrderId) {
        if (!dataAccessScope.hasPermission("Ecwms:Locin:Order:GetById") || !dataAccessScope.hasPermission("Ecwms:Locin:Order:Print")) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        var order = visible(locinOrderId);
        if (order.getLocinStatus() == null || order.getLocinStatus().getCode() < LocinStatusEnum.AUDITED.getCode()) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "只允许打印已审核及后续有效状态的入库订单");
        }
        return order;
    }

    private LocinOrder visible(String id) {
        var order = locinOrderService.getOptById(id)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "入库单据不存在"));
        dataAccessScope.requireVisible(order.getSysOrgCode(), order.getCreateId());
        return order;
    }

    private LocinOrder lock(String id, Long version) {
        locinCatalog.lockWarehouse(visible(id).getWarehouseId());
        var order = locinOrderService.getByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "入库单据不存在"));
        if (!Objects.equals(version, order.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return order;
    }

    private void requireUnreferenced(String id) {
        if (locinJobService.exists(Wrappers.<LocinJob>lambdaQuery().eq(LocinJob::getLocinOrderId, id)
                .ne(LocinJob::getLocinStatus, LocinStatusEnum.VOID))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "请先处理关联的入库作业");
        }
    }
}
