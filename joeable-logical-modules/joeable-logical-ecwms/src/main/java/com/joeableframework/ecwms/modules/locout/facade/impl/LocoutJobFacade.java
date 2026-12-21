package com.joeableframework.ecwms.modules.locout.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.LocoutTypeEnum;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.locin.facade.impl.InboundCatalog;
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
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutOrderService;
import com.joeableframework.ecwms.modules.locout.service.LocoutOrderProgress;
import com.joeableframework.ecwms.modules.stock.service.StockCapacity;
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

    private final BaseAccess access;
    private final InboundCatalog catalog;
    private final StockCapacity stockCapacity;
    private final OutboundAttributes attributes;
    private final LocoutJobLines lines;
    private final OutboundFiles files;
    private final LocoutJobConvert locoutJobConvert;
    private final ILocoutJobService locoutJobService;
    private final OutboundAssignment assignment;
    private final LocoutOrderProgress progress;
    private final LocoutOrderLines orderLines;
    private final ILocoutOrderService locoutOrderService;

    @Override
    public R<PageResult<LocoutJobDetail>> doPageGrid(LocoutJobPageQuery query) {
        var page = locoutJobService.listPage(query);
        return R.ok(new PageResult<>(lines.rows(page.getItems(), false, false), page.getTotal()));
    }

    @Override
    public R<LocoutJobDetail> doGetById(String locoutJobId, boolean edit) {
        if (edit && !access.hasPermission("Ecwms:Locout:Job:UpdateById")) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        var detail = lines.rows(List.of(visible(locoutJobId)), true, edit).getFirst();
        if (access.hasPermission("Ecwms:Locout:Job:Attachment") || access.hasPermission("Ecwms:Locout:Job:Attachments")) {
            detail.setAttachments(files.list(locoutJobId));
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
        var order = assignment.lock(param.getLocoutOrderId());
        var job = locoutJobConvert.toEntity(param);
        checkJob(job);
        job.setLocoutJobNo(locoutJobService.getNextNumber(warehouse.getWarehouseCode(), warehouse.getTimeZone()));
        job.setSysOrgCode(warehouse.getSysOrgCode());
        job.setLocoutStatus(LocoutStatusEnum.DRAFT);
        attributes.store(job.getEntrusterId(), null, param.getLocoutExtJson(), job::setLocoutExtJson);
        var tasks = lines.prepare(job, param.getItems());
        assignment.check(order, job, tasks);
        OutboundTotals.fill(job, tasks);
        OutboundChecks.saved(locoutJobService.save(job));
        lines.replace(job.getLocoutJobId(), tasks, false);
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
        attributes.store(job.getEntrusterId(), job.getLocoutExtJson(), param.getLocoutExtJson(), job::setLocoutExtJson);
        var tasks = lines.prepare(job, param.getItems());
        assignment.check(locked.getOrder(), job, tasks);
        OutboundTotals.fill(job, tasks);
        OutboundChecks.updated(locoutJobService.updateById(job));
        lines.replace(job.getLocoutJobId(), tasks, true);
        return R.ok(job.getLocoutJobId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doAuditById(LocoutJobAuditParam param) {
        var locked = lock(param.getLocoutJobId(), param.getVersion());
        var job = locked.getJob();
        var tasks = lines.list(job.getLocoutJobId());
        if (param.getAudit()) {
            if (job.getLocoutStatus() != LocoutStatusEnum.DRAFT) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
            }
            checkJob(job);
            if (tasks.isEmpty()) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "作业缺少商品任务");
            }
            tasks.forEach(task -> lines.validate(task, true));
            assignment.check(locked.getOrder(), job, tasks);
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
        lines.status(tasks, job.getLocoutStatus());
        OutboundChecks.updated(locoutJobService.updateById(job));
        progress.refresh(job.getLocoutOrderId());
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doVoid(LocoutJobActionParam param) {
        var job = lock(param.getLocoutJobId(), param.getVersion()).getJob();
        if (job.getLocoutStatus() != LocoutStatusEnum.DRAFT) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
        }
        lines.status(lines.list(job.getLocoutJobId()), LocoutStatusEnum.VOID);
        job.setLocoutStatus(LocoutStatusEnum.VOID);
        OutboundChecks.updated(locoutJobService.updateById(job));
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doDeleteById(LocoutJobActionParam param) {
        var job = lock(param.getLocoutJobId(), param.getVersion()).getJob();
        if (job.getLocoutStatus() != LocoutStatusEnum.DRAFT) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
        }
        if (!files.list(job.getLocoutJobId()).isEmpty()) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "请先移除关联的作业附件");
        }
        lines.remove(job.getLocoutJobId());
        OutboundChecks.updated(locoutJobService.deleteById(job.getLocoutJobId()));
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doAttachments(LocoutAttachmentSaveParam param) {
        var job = lock(param.getLocoutJobId(), param.getVersion()).getJob();
        if (job.getLocoutStatus() == LocoutStatusEnum.VOID) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "作废单据不能修改附件");
        }
        files.store(job.getLocoutJobId(), param.getAttachments());
        OutboundChecks.updated(locoutJobService.updateById(job));
        return R.ok();
    }

    @Override
    public void doAttachment(String locoutJobId, String locoutJobAttachmentId, HttpServletResponse response) throws IOException {
        visible(locoutJobId);
        files.download(locoutJobId, locoutJobAttachmentId, response);
    }

    private LocoutJob visible(String id) {
        var job = locoutJobService.getOptById(id).orElseThrow(OutboundChecks::missing);
        access.requireVisible(job.getSysOrgCode(), job.getCreateId());
        return job;
    }

    private LockedJob lock(String id, Long version) {
        var current = visible(id);
        stockCapacity.lockWarehouse(current.getWarehouseId());
        var order = assignment.lock(current.getLocoutOrderId());
        var job = locoutJobService.getByIdForUpdate(id).orElseThrow(OutboundChecks::missing);
        OutboundChecks.version(version, job.getVersion());
        return new LockedJob(job, order);
    }

    @Value
    private static class LockedJob {
        LocoutJob job;
        LocoutOrder order;
    }

    private void checkJob(LocoutJob job) {
        String entruster = job.getEntrusterId();
        access.requireService(job.getWarehouseId(), entruster);
        access.requireCountry(job.getConsigneeCountryCode());
        if (job.getLocoutType() == LocoutTypeEnum.LOSS) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "盘亏由盘点业务处理");
        }
        catalog.requirePartner(entruster, job.getCarrierId(), CustomerTypeEnum.CARRIER);
        Stream.of(job.getLoadingTeamId(), job.getForkliftTeamId(), job.getCraneProviderId(), job.getTallyCompanyId())
                .filter(Objects::nonNull).distinct().forEach(id -> catalog.requirePartner(entruster, id, CustomerTypeEnum.PROVIDER));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doBatchCreate(LocoutOrderBatchParam param) {
        var selected = new HashSet<String>();
        for (var request : param.getItems()) {
            if (!selected.add(request.getLocoutOrderId())) {
                throw new BusinessException(ResultCode.DUPLICATE_ITEM, "不能重复下达同一订单");
            }
            var header = locoutOrderService.getOptById(request.getLocoutOrderId()).orElseThrow(OutboundChecks::missing);
            stockCapacity.lockWarehouse(header.getWarehouseId());
            var order = assignment.lock(request.getLocoutOrderId());
            OutboundChecks.version(request.getVersion(), order.getVersion());
            var detail = orderLines.rows(List.of(order), true, true).getFirst();
            var draft = locoutJobConvert.toDraft(detail);
            var tasks = new ArrayList<LocoutJobTaskItemParam>();
            for (var item : detail.getItems()) {
                if (item.getAvailableQty().signum() > 0) {
                    tasks.add(assignment.remaining(item));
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
