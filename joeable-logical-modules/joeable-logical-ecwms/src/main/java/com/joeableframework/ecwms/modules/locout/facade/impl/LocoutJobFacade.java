package com.joeableframework.ecwms.modules.locout.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.LocoutTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.catalog.PartnerCatalog;
import com.joeableframework.ecwms.modules.basedata.catalog.StandardDataValidator;
import com.joeableframework.ecwms.modules.locout.convert.LocoutJobConvert;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutAttachmentSaveParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobActionParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobAuditParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobBatchParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobCreateParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobTaskItemParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobUpdateParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderBatchParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutJobDetail;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutOrder;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutJobFacade;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutExtFields;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutJobAttachmentBinding;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutJobTaskAssembler;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutOrderAssignment;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutOrderItemAssembler;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutOrderProgress;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutTotalsCalculator;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobTaskItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutOrderService;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import com.joeableframework.security.util.SecurityUtil;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class LocoutJobFacade implements ILocoutJobFacade {

    private final DataAccessScope dataAccessScope;
    private final StandardDataValidator standardDataValidator;
    private final PartnerCatalog partnerCatalog;
    private final StockCapacity stockCapacity;
    private final LocoutExtFields locoutExtFields;
    private final LocoutJobTaskAssembler locoutJobTaskAssembler;
    private final ILocoutJobTaskItemService locoutJobTaskItemService;
    private final LocoutJobAttachmentBinding locoutJobAttachmentBinding;
    private final LocoutJobConvert locoutJobConvert;
    private final ILocoutJobService locoutJobService;
    private final LocoutOrderAssignment locoutOrderAssignment;
    private final LocoutOrderProgress locoutOrderProgress;
    private final LocoutOrderItemAssembler locoutOrderItemAssembler;
    private final ILocoutOrderService locoutOrderService;

    @Override
    public R<PageResult<LocoutJobDetail>> doPageGrid(LocoutJobPageQuery query) {
        var page = locoutJobService.listPage(query);
        return R.ok(new PageResult<>(locoutJobTaskAssembler.rows(page.getItems(), false, false), page.getTotal()));
    }

    @Override
    public R<LocoutJobDetail> doGetById(String locoutJobId, boolean edit) {
        if (edit && !dataAccessScope.hasPermission("Ecwms:Locout:Job:UpdateById")) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        var detail = locoutJobTaskAssembler.rows(List.of(visible(locoutJobId)), true, edit).getFirst();
        if (dataAccessScope.hasPermission("Ecwms:Locout:Job:Attachment") || dataAccessScope.hasPermission("Ecwms:Locout:Job:Attachments")) {
            detail.setAttachments(locoutJobAttachmentBinding.list(locoutJobId));
        }
        return R.ok(detail);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doCreate(LocoutJobCreateParam param) {
        if (param.getLocoutOrderId() != null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请从订单下达作业");
        }
        return create(param);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doCreateFromOrder(LocoutJobCreateParam param) {
        if (param.getLocoutOrderId() == null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "缺少出库订单");
        }
        return create(param);
    }

    private R<String> create(LocoutJobCreateParam param) {
        var warehouse = stockCapacity.lockWarehouse(param.getWarehouseId());
        var order = locoutOrderAssignment.lock(param.getLocoutOrderId());
        var job = locoutJobConvert.toEntity(param);
        checkJob(job);
        job.setLocoutJobNo(locoutJobService.getNextNumber(warehouse.getWarehouseCode(), warehouse.getTimeZone()));
        job.setSysOrgCode(warehouse.getSysOrgCode());
        job.setLocoutStatus(LocoutStatusEnum.DRAFT);
        locoutExtFields.store(job.getEntrusterId(), null, param.getLocoutExtJson(), job::setLocoutExtJson);
        var tasks = locoutJobTaskAssembler.prepare(job, param.getItems());
        locoutOrderAssignment.check(order, job, tasks);
        LocoutTotalsCalculator.fill(job, tasks);
        if (!locoutJobService.save(job)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        locoutJobTaskItemService.saveByJobId(job.getLocoutJobId(), tasks, false);
        return R.ok(job.getLocoutJobId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doUpdateById(LocoutJobUpdateParam param) {
        var locked = lock(param.getLocoutJobId(), param.getVersion());
        var job = locked.getJob();
        if (job.getLocoutStatus() != LocoutStatusEnum.DRAFT) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
        }
        if (!job.getWarehouseId().equals(param.getWarehouseId())
                || !job.getEntrusterId().equals(param.getEntrusterId())
                || !Objects.equals(job.getLocoutOrderId(), param.getLocoutOrderId())) {
            throw new BusinessException(ResultCode.IMMUTABLE_FIELD, "仓库、委托人和关联订单不可变更");
        }
        locoutJobConvert.toEntity(param, job);
        checkJob(job);
        locoutExtFields.store(job.getEntrusterId(), job.getLocoutExtJson(), param.getLocoutExtJson(), job::setLocoutExtJson);
        var tasks = locoutJobTaskAssembler.prepare(job, param.getItems());
        locoutOrderAssignment.check(locked.getOrder(), job, tasks);
        LocoutTotalsCalculator.fill(job, tasks);
        if (!locoutJobService.updateById(job)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        locoutJobTaskItemService.saveByJobId(job.getLocoutJobId(), tasks, true);
        return R.ok(job.getLocoutJobId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doAuditById(LocoutJobAuditParam param) {
        var locked = lock(param.getLocoutJobId(), param.getVersion());
        var job = locked.getJob();
        var tasks = locoutJobTaskItemService.listByJobIds(List.of(job.getLocoutJobId()));
        if (param.getAudit()) {
            if (job.getLocoutStatus() != LocoutStatusEnum.DRAFT) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
            }
            checkJob(job);
            if (tasks.isEmpty()) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "作业缺少商品任务");
            }
            tasks.forEach(task -> locoutJobTaskAssembler.validate(task, true));
            locoutOrderAssignment.check(locked.getOrder(), job, tasks);
            job.setLocoutStatus(LocoutStatusEnum.AUDITED);
            job.setAuditId(SecurityUtil.requireLoginUser().getSysUserId());
            job.setAuditTime(LocalDateTime.now());
        } else {
            if (job.getLocoutStatus() != LocoutStatusEnum.AUDITED || tasks.stream().anyMatch(task ->
                    task.getPlanQty().signum() != 0)) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅已审核且尚未安排计划的作业允许撤审");
            }
            job.setLocoutStatus(LocoutStatusEnum.DRAFT);
            job.setAuditId(null);
            job.setAuditTime(null);
        }
        locoutJobTaskItemService.updateStatus(tasks, job.getLocoutStatus());
        if (!locoutJobService.updateById(job)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        locoutOrderProgress.refresh(job.getLocoutOrderId());
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doVoid(LocoutJobActionParam param) {
        var job = lock(param.getLocoutJobId(), param.getVersion()).getJob();
        if (job.getLocoutStatus() != LocoutStatusEnum.DRAFT) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
        }
        locoutJobTaskItemService.updateStatus(locoutJobTaskItemService.listByJobIds(List.of(job.getLocoutJobId())), LocoutStatusEnum.VOID);
        job.setLocoutStatus(LocoutStatusEnum.VOID);
        if (!locoutJobService.updateById(job)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doDeleteById(LocoutJobActionParam param) {
        var job = lock(param.getLocoutJobId(), param.getVersion()).getJob();
        if (job.getLocoutStatus() != LocoutStatusEnum.DRAFT) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
        }
        if (!locoutJobAttachmentBinding.list(job.getLocoutJobId()).isEmpty()) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "请先移除关联的作业附件");
        }
        locoutJobTaskItemService.deleteByJobId(job.getLocoutJobId());
        if (!locoutJobService.deleteById(job.getLocoutJobId())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doAttachments(LocoutAttachmentSaveParam param) {
        var job = lock(param.getLocoutJobId(), param.getVersion()).getJob();
        if (job.getLocoutStatus() == LocoutStatusEnum.VOID) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "作废单据不能修改附件");
        }
        locoutJobAttachmentBinding.store(job.getLocoutJobId(), param.getAttachments());
        if (!locoutJobService.updateById(job)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    @Override
    public void doAttachment(String locoutJobId, String locoutJobAttachmentId, HttpServletResponse response) throws IOException {
        visible(locoutJobId);
        locoutJobAttachmentBinding.download(locoutJobId, locoutJobAttachmentId, response);
    }

    private LocoutJob visible(String id) {
        var job = locoutJobService.getOptById(id)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "出库单据不存在"));
        dataAccessScope.requireVisible(job.getSysOrgCode(), job.getCreateId());
        return job;
    }

    private LockedJob lock(String id, Long version) {
        var current = visible(id);
        stockCapacity.lockWarehouse(current.getWarehouseId());
        var order = locoutOrderAssignment.lock(current.getLocoutOrderId());
        var job = locoutJobService.getByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "出库单据不存在"));
        if (!Objects.equals(version, job.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return new LockedJob(job, order);
    }

    @Value
    private static class LockedJob {
        LocoutJob job;
        LocoutOrder order;
    }

    private void checkJob(LocoutJob job) {
        String entruster = job.getEntrusterId();
        dataAccessScope.requireService(job.getWarehouseId(), entruster);
        standardDataValidator.requireCountry(job.getConsigneeCountryCode());
        if (job.getLocoutType() == LocoutTypeEnum.LOSS) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "盘亏由盘点业务处理");
        }
        partnerCatalog.requirePartner(entruster, job.getCarrierId(), CustomerTypeEnum.CARRIER);
        Stream.of(job.getLoadingTeamId(), job.getForkliftTeamId(), job.getCraneProviderId(), job.getTallyCompanyId())
                .filter(Objects::nonNull).distinct().forEach(id -> partnerCatalog.requirePartner(entruster, id, CustomerTypeEnum.PROVIDER));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doBatchCreate(LocoutOrderBatchParam param) {
        var selected = new HashSet<String>();
        for (var request : param.getItems()) {
            if (!selected.add(request.getLocoutOrderId())) {
                throw new BusinessException(ResultCode.DUPLICATE_ITEM, "不能重复下达同一订单");
            }
            var header = locoutOrderService.getOptById(request.getLocoutOrderId())
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "出库单据不存在"));
            stockCapacity.lockWarehouse(header.getWarehouseId());
            var order = locoutOrderAssignment.lock(request.getLocoutOrderId());
            if (!Objects.equals(request.getVersion(), order.getVersion())) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
            var detail = locoutOrderItemAssembler.rows(List.of(order), true, true).getFirst();
            var draft = locoutJobConvert.toDraft(detail);
            var tasks = new ArrayList<LocoutJobTaskItemParam>();
            for (var item : detail.getItems()) {
                if (item.getAvailableQty().signum() > 0) {
                    tasks.add(locoutOrderAssignment.remaining(item));
                }
            }
            if (tasks.isEmpty()) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "订单没有可下达的明细");
            }
            draft.setItems(tasks);
            create(draft);
        }
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doBatchAudit(LocoutJobBatchParam param) {
        for (var request : param.getItems()) {
            var audit = new LocoutJobAuditParam();
            audit.setLocoutJobId(request.getLocoutJobId());
            audit.setVersion(request.getVersion());
            audit.setAudit(true);
            doAuditById(audit);
        }
        return R.ok();
    }
}
