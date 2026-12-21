package com.joeableframework.ecwms.modules.locin.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.locin.convert.LocinJobConvert;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinAttachmentSaveParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobActionParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobAuditParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobCreateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobPageQuery;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobUpdateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinJobDetail;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrder;
import com.joeableframework.ecwms.modules.locin.facade.ILocinJobFacade;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinCatalog;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinExtFields;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobAttachmentBinding;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobTaskAssembler;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinOrderAssignment;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinOrderProgress;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinTotalsCalculator;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobService;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobTaskItemService;
import com.joeableframework.security.util.SecurityUtil;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class LocinJobFacade implements ILocinJobFacade {

    private final DataAccessScope dataAccessScope;
    private final LocinCatalog locinCatalog;
    private final LocinExtFields locinExtFields;
    private final LocinJobTaskAssembler locinJobTaskAssembler;
    private final ILocinJobTaskItemService locinJobTaskItemService;
    private final LocinJobAttachmentBinding locinJobAttachmentBinding;
    private final LocinJobConvert locinJobConvert;
    private final ILocinJobService locinJobService;
    private final LocinOrderAssignment locinOrderAssignment;
    private final LocinOrderProgress locinOrderProgress;

    @Override
    public R<PageResult<LocinJobDetail>> doPageGrid(LocinJobPageQuery query) {
        var page = locinJobService.listPage(query);
        return R.ok(new PageResult<>(locinJobTaskAssembler.rows(page.getItems(), false, false), page.getTotal()));
    }

    @Override
    public R<LocinJobDetail> doGetById(String locinJobId, boolean edit) {
        if (edit && !dataAccessScope.hasPermission("Ecwms:Locin:Job:UpdateById")) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        var detail = locinJobTaskAssembler.rows(List.of(visible(locinJobId)), true, edit).getFirst();
        if (dataAccessScope.hasPermission("Ecwms:Locin:Job:Attachment") || dataAccessScope.hasPermission("Ecwms:Locin:Job:Attachments")) {
            detail.setAttachments(locinJobAttachmentBinding.list(locinJobId));
        }
        return R.ok(detail);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doCreate(LocinJobCreateParam param) {
        var warehouse = locinCatalog.lockWarehouse(param.getWarehouseId());
        var order = locinOrderAssignment.lock(param.getLocinOrderId());
        var job = locinJobConvert.toEntity(param);
        locinCatalog.checkJob(job);
        job.setLocinJobNo(locinJobService.getNextNumber(warehouse.getWarehouseCode(), warehouse.getTimeZone()));
        job.setSysOrgCode(warehouse.getSysOrgCode());
        job.setLocinStatus(LocinStatusEnum.DRAFT);
        locinExtFields.store(job.getEntrusterId(), null, param.getLocinExtJson(), job::setLocinExtJson);
        var tasks = locinJobTaskAssembler.prepare(job, param.getItems());
        locinOrderAssignment.check(order, job, tasks);
        LocinTotalsCalculator.fill(job, tasks);
        if (!locinJobService.save(job)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        locinJobTaskItemService.saveByJobId(job.getLocinJobId(), tasks, false);
        return R.ok(job.getLocinJobId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doUpdateById(LocinJobUpdateParam param) {
        var locked = lock(param.getLocinJobId(), param.getVersion());
        var job = locked.getJob();
        if (job.getLocinStatus() != LocinStatusEnum.DRAFT) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
        }
        if (!job.getWarehouseId().equals(param.getWarehouseId())
                || !job.getEntrusterId().equals(param.getEntrusterId())
                || !Objects.equals(job.getLocinOrderId(), param.getLocinOrderId())) {
            throw new BusinessException(ResultCode.IMMUTABLE_FIELD, "仓库、委托人和关联订单不可变更");
        }
        locinJobConvert.toEntity(param, job);
        locinCatalog.checkJob(job);
        locinExtFields.store(job.getEntrusterId(), job.getLocinExtJson(), param.getLocinExtJson(), job::setLocinExtJson);
        var tasks = locinJobTaskAssembler.prepare(job, param.getItems());
        locinOrderAssignment.check(locked.getOrder(), job, tasks);
        LocinTotalsCalculator.fill(job, tasks);
        if (!locinJobService.updateById(job)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        locinJobTaskItemService.saveByJobId(job.getLocinJobId(), tasks, true);
        return R.ok(job.getLocinJobId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doAuditById(LocinJobAuditParam param) {
        var locked = lock(param.getLocinJobId(), param.getVersion());
        var job = locked.getJob();
        var tasks = locinJobTaskItemService.listByJobIds(List.of(job.getLocinJobId()));
        if (param.getAudit()) {
            if (job.getLocinStatus() != LocinStatusEnum.DRAFT) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
            }
            locinCatalog.checkJob(job);
            if (tasks.isEmpty()) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "作业缺少商品任务");
            }
            tasks.forEach(task -> locinJobTaskAssembler.validate(task, true));
            locinOrderAssignment.check(locked.getOrder(), job, tasks);
            job.setLocinStatus(LocinStatusEnum.AUDITED);
            job.setAuditId(SecurityUtil.requireLoginUser().getSysUserId());
            job.setAuditTime(LocalDateTime.now());
        } else {
            if (job.getLocinStatus() != LocinStatusEnum.AUDITED || tasks.stream().anyMatch(task ->
                    task.getActQty().signum() != 0 || Boolean.TRUE.equals(task.getForced()))) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅已审核且尚未收货的作业允许撤审");
            }
            job.setLocinStatus(LocinStatusEnum.DRAFT);
            job.setAuditId(null);
            job.setAuditTime(null);
        }
        locinJobTaskItemService.updateStatus(tasks, job.getLocinStatus());
        if (!locinJobService.updateById(job)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        locinOrderProgress.refresh(job.getLocinOrderId());
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doVoid(LocinJobActionParam param) {
        var job = lock(param.getLocinJobId(), param.getVersion()).getJob();
        if (job.getLocinStatus() != LocinStatusEnum.DRAFT) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
        }
        locinJobTaskItemService.updateStatus(locinJobTaskItemService.listByJobIds(List.of(job.getLocinJobId())), LocinStatusEnum.VOID);
        job.setLocinStatus(LocinStatusEnum.VOID);
        if (!locinJobService.updateById(job)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doDeleteById(LocinJobActionParam param) {
        var job = lock(param.getLocinJobId(), param.getVersion()).getJob();
        if (job.getLocinStatus() != LocinStatusEnum.DRAFT) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
        }
        if (!locinJobAttachmentBinding.list(job.getLocinJobId()).isEmpty()) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "请先移除关联的作业附件");
        }
        locinJobTaskItemService.deleteByJobId(job.getLocinJobId());
        if (!locinJobService.deleteById(job.getLocinJobId())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doAttachments(LocinAttachmentSaveParam param) {
        var job = lock(param.getLocinJobId(), param.getVersion()).getJob();
        if (job.getLocinStatus() == LocinStatusEnum.VOID) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "作废单据不能修改附件");
        }
        locinJobAttachmentBinding.store(job.getLocinJobId(), param.getAttachments());
        if (!locinJobService.updateById(job)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    @Override
    public void doAttachment(String locinJobId, String locinJobAttachmentId, HttpServletResponse response) throws IOException {
        visible(locinJobId);
        locinJobAttachmentBinding.download(locinJobId, locinJobAttachmentId, response);
    }

    private LocinJob visible(String id) {
        var job = locinJobService.getOptById(id)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "入库单据不存在"));
        dataAccessScope.requireVisible(job.getSysOrgCode(), job.getCreateId());
        return job;
    }

    private LockedJob lock(String id, Long version) {
        var current = visible(id);
        locinCatalog.lockWarehouse(current.getWarehouseId());
        var order = locinOrderAssignment.lock(current.getLocinOrderId());
        var job = locinJobService.getByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "入库单据不存在"));
        if (!Objects.equals(version, job.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return new LockedJob(job, order);
    }

    @Value
    private static class LockedJob {
        LocinJob job;
        LocinOrder order;
    }
}
