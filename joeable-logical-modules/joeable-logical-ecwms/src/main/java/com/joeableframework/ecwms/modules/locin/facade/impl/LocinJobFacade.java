package com.joeableframework.ecwms.modules.locin.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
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
import com.joeableframework.ecwms.modules.locin.service.ILocinJobService;
import com.joeableframework.ecwms.modules.locin.service.OrderProgress;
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

    private final BaseAccess access;
    private final InboundCatalog catalog;
    private final InboundAttributes attributes;
    private final LocinJobLines lines;
    private final InboundFiles files;
    private final LocinJobConvert locinJobConvert;
    private final ILocinJobService locinJobService;
    private final OrderAssignment assignment;
    private final OrderProgress progress;

    @Override
    public R<PageResult<LocinJobDetail>> doPageGrid(LocinJobPageQuery query) {
        var page = locinJobService.listPage(query);
        return R.ok(new PageResult<>(lines.rows(page.getItems(), false, false), page.getTotal()));
    }

    @Override
    public R<LocinJobDetail> doGetById(String locinJobId, boolean edit) {
        if (edit && !access.hasPermission("Ecwms:Locin:Job:UpdateById")) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        var detail = lines.rows(List.of(visible(locinJobId)), true, edit).getFirst();
        if (access.hasPermission("Ecwms:Locin:Job:Attachment") || access.hasPermission("Ecwms:Locin:Job:Attachments")) {
            detail.setAttachments(files.list(locinJobId));
        }
        return R.ok(detail);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doCreate(LocinJobCreateParam param) {
        var warehouse = catalog.lockWarehouse(param.getWarehouseId());
        var order = assignment.lock(param.getLocinOrderId());
        var job = locinJobConvert.toEntity(param);
        catalog.checkJob(job);
        job.setLocinJobNo(locinJobService.getNextNumber(warehouse.getWarehouseCode(), warehouse.getTimeZone()));
        job.setSysOrgCode(warehouse.getSysOrgCode());
        job.setLocinStatus(LocinStatusEnum.DRAFT);
        attributes.store(job.getEntrusterId(), null, param.getLocinExtJson(), job::setLocinExtJson);
        var tasks = lines.prepare(job, param.getItems());
        assignment.check(order, job, tasks);
        InboundTotals.fill(job, tasks);
        InboundChecks.saved(locinJobService.save(job));
        lines.replace(job.getLocinJobId(), tasks, false);
        return R.ok(job.getLocinJobId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doUpdateById(LocinJobUpdateParam param) {
        var locked = lock(param.getLocinJobId(), param.getVersion());
        var job = locked.getJob();
        InboundChecks.draft(job.getLocinStatus());
        if (!job.getWarehouseId().equals(param.getWarehouseId())
                || !job.getEntrusterId().equals(param.getEntrusterId())
                || !Objects.equals(job.getLocinOrderId(), param.getLocinOrderId())) {
            throw new BusinessException(ResultCode.IMMUTABLE_FIELD, "仓库、委托人和关联订单不可变更");
        }
        locinJobConvert.toEntity(param, job);
        catalog.checkJob(job);
        attributes.store(job.getEntrusterId(), job.getLocinExtJson(), param.getLocinExtJson(), job::setLocinExtJson);
        var tasks = lines.prepare(job, param.getItems());
        assignment.check(locked.getOrder(), job, tasks);
        InboundTotals.fill(job, tasks);
        InboundChecks.updated(locinJobService.updateById(job));
        lines.replace(job.getLocinJobId(), tasks, true);
        return R.ok(job.getLocinJobId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doAuditById(LocinJobAuditParam param) {
        var locked = lock(param.getLocinJobId(), param.getVersion());
        var job = locked.getJob();
        var tasks = lines.list(job.getLocinJobId());
        if (param.getAudit()) {
            InboundChecks.draft(job.getLocinStatus());
            catalog.checkJob(job);
            if (tasks.isEmpty()) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "作业缺少商品任务");
            }
            tasks.forEach(task -> lines.validate(task, true));
            assignment.check(locked.getOrder(), job, tasks);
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
        lines.status(tasks, job.getLocinStatus());
        InboundChecks.updated(locinJobService.updateById(job));
        progress.refresh(job.getLocinOrderId());
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doVoid(LocinJobActionParam param) {
        var job = lock(param.getLocinJobId(), param.getVersion()).getJob();
        InboundChecks.draft(job.getLocinStatus());
        lines.status(lines.list(job.getLocinJobId()), LocinStatusEnum.VOID);
        job.setLocinStatus(LocinStatusEnum.VOID);
        InboundChecks.updated(locinJobService.updateById(job));
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doDeleteById(LocinJobActionParam param) {
        var job = lock(param.getLocinJobId(), param.getVersion()).getJob();
        InboundChecks.draft(job.getLocinStatus());
        if (!files.list(job.getLocinJobId()).isEmpty()) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "请先移除关联的作业附件");
        }
        lines.remove(job.getLocinJobId());
        InboundChecks.updated(locinJobService.deleteById(job.getLocinJobId()));
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doAttachments(LocinAttachmentSaveParam param) {
        var job = lock(param.getLocinJobId(), param.getVersion()).getJob();
        if (job.getLocinStatus() == LocinStatusEnum.VOID) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "作废单据不能修改附件");
        }
        files.store(job.getLocinJobId(), param.getAttachments());
        InboundChecks.updated(locinJobService.updateById(job));
        return R.ok();
    }

    @Override
    public void doAttachment(String locinJobId, String locinJobAttachmentId, HttpServletResponse response) throws IOException {
        visible(locinJobId);
        files.download(locinJobId, locinJobAttachmentId, response);
    }

    private LocinJob visible(String id) {
        var job = locinJobService.getOptById(id).orElseThrow(InboundChecks::missing);
        access.requireVisible(job.getSysOrgCode(), job.getCreateId());
        return job;
    }

    private LockedJob lock(String id, Long version) {
        var current = visible(id);
        catalog.lockWarehouse(current.getWarehouseId());
        var order = assignment.lock(current.getLocinOrderId());
        var job = locinJobService.getByIdForUpdate(id).orElseThrow(InboundChecks::missing);
        InboundChecks.version(version, job.getVersion());
        return new LockedJob(job, order);
    }

    @Value
    private static class LockedJob {
        LocinJob job;
        LocinOrder order;
    }
}
