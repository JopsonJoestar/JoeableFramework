package com.joeableframework.ecwms.modules.locout.facade.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobPickItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobReviewItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutLoad;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutLoadItem;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobPickItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobReviewItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobTaskItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutLoadItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutLoadService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 在仓库锁和业务事务内自下而上重算。作业按各行完成情况判定进度，绝不跨计量单位比较总量。 */
@Component
@RequiredArgsConstructor
public class LocoutJobProgress {

    private final ILocoutJobService locoutJobService;
    private final ILocoutJobTaskItemService locoutJobTaskItemService;
    private final ILocoutJobPickItemService locoutJobPickItemService;
    private final ILocoutJobReviewItemService locoutJobReviewItemService;
    private final ILocoutLoadItemService locoutLoadItemService;
    private final ILocoutLoadService locoutLoadService;
    private final LocoutWaveProgress locoutWaveProgress;

    public void refresh(String locoutJobId) {
        var job = locoutJobService.getOptById(locoutJobId)
                .filter(row -> row.getLocoutStatus() != LocoutStatusEnum.DRAFT && row.getLocoutStatus() != LocoutStatusEnum.VOID)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_CONFLICT, "作业未审核或已作废"));
        var tasks = locoutJobTaskItemService.list(Wrappers.<LocoutJobTaskItem>lambdaQuery()
                .eq(LocoutJobTaskItem::getLocoutJobId, locoutJobId).ne(LocoutJobTaskItem::getLocoutStatus, LocoutStatusEnum.VOID));
        var picks = locoutJobPickItemService.list(Wrappers.<LocoutJobPickItem>lambdaQuery()
                .eq(LocoutJobPickItem::getLocoutJobId, locoutJobId).ne(LocoutJobPickItem::getLocoutStatus, LocoutStatusEnum.VOID));
        var reviews = locoutJobReviewItemService.list(Wrappers.<LocoutJobReviewItem>lambdaQuery()
                .eq(LocoutJobReviewItem::getLocoutJobId, locoutJobId).ne(LocoutJobReviewItem::getLocoutStatus, LocoutStatusEnum.VOID));
        var loads = locoutLoadItemService.list(Wrappers.<LocoutLoadItem>lambdaQuery()
                .eq(LocoutLoadItem::getLocoutJobId, locoutJobId).eq(LocoutLoadItem::getLocoutStatus, LocoutStatusEnum.LOADED));
        var loadsByReview = loads.stream().collect(Collectors.groupingBy(LocoutLoadItem::getLocoutJobReviewItemId));
        for (var review : reviews) {
            if (LocoutTaskProgress.review(review, loadsByReview.getOrDefault(review.getLocoutJobReviewItemId(), List.of()))
                    && !locoutJobReviewItemService.updateById(review)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
        var reviewsByPick = reviews.stream().collect(Collectors.groupingBy(LocoutJobReviewItem::getLocoutJobPickItemId));
        for (var pick : picks) {
            if (LocoutTaskProgress.pick(pick, reviewsByPick.getOrDefault(pick.getLocoutJobPickItemId(), List.of()))
                    && !locoutJobPickItemService.updateById(pick)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
        var picksByTask = picks.stream().collect(Collectors.groupingBy(LocoutJobPickItem::getLocoutJobTaskItemId));
        var reviewsByTask = reviews.stream().collect(Collectors.groupingBy(LocoutJobReviewItem::getLocoutJobTaskItemId));
        for (var task : tasks) {
            var id = task.getLocoutJobTaskItemId();
            if (LocoutTaskProgress.task(task, picksByTask.getOrDefault(id, List.of()), reviewsByTask.getOrDefault(id, List.of()))
                    && !locoutJobTaskItemService.updateById(task)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
        var status = status(tasks);
        job.setLocoutStatus(status);
        job.setPlanTime(tasks.stream().filter(task -> task.getPlanQty().signum() > 0)
                .map(LocoutJobTaskItem::getPlanTime).filter(Objects::nonNull).max(LocalDateTime::compareTo).orElse(null));
        if (status.getCode() >= LocoutStatusEnum.PICKED.getCode()) {
            job.setPickTime(picks.stream().map(LocoutJobPickItem::getPickTime).filter(Objects::nonNull)
                    .max(LocalDateTime::compareTo).orElse(null));
        } else {
            job.setPickTime(null);
            job.setSortId(null);
            job.setSortTime(null);
        }
        if (status == LocoutStatusEnum.LOADED) {
            var loadIds = loads.stream().map(LocoutLoadItem::getLocoutLoadId).distinct().toList();
            job.setLoadTime(locoutLoadService.listByIds(loadIds).stream().map(LocoutLoad::getLoadTime)
                    .filter(Objects::nonNull).max(LocalDateTime::compareTo)
                    .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE, "缺少实际装车时间")));
        } else {
            job.setLoadTime(null);
        }
        if (!locoutJobService.updateById(job)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        if (job.getLocoutJobWaveId() != null) {
            locoutWaveProgress.refresh(job.getLocoutJobWaveId());
        }
    }

    static LocoutStatusEnum status(List<LocoutJobTaskItem> tasks) {
        if (tasks.isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "作业缺少有效任务");
        }
        if (tasks.stream().anyMatch(row -> row.getLoadQty().signum() > 0)) {
            return complete(tasks, LocoutJobTaskItem::getLoadQty) ? LocoutStatusEnum.LOADED : LocoutStatusEnum.LOADING;
        }
        if (tasks.stream().anyMatch(row -> row.getReviewQty().signum() > 0)) {
            return complete(tasks, LocoutJobTaskItem::getReviewQty) ? LocoutStatusEnum.REVIEWED : LocoutStatusEnum.REVIEWING;
        }
        if (tasks.stream().anyMatch(row -> row.getPickQty().signum() > 0)) {
            return complete(tasks, LocoutJobTaskItem::getPickQty) ? LocoutStatusEnum.PICKED : LocoutStatusEnum.PICKING;
        }
        if (tasks.stream().anyMatch(row -> row.getPlanQty().signum() > 0)) {
            return complete(tasks, LocoutJobTaskItem::getPlanQty) ? LocoutStatusEnum.ALLOCATED : LocoutStatusEnum.ALLOCATING;
        }
        return LocoutStatusEnum.AUDITED;
    }

    private static boolean complete(List<LocoutJobTaskItem> tasks, Function<LocoutJobTaskItem, BigDecimal> amount) {
        return tasks.stream().allMatch(row -> row.getTaskQty().compareTo(amount.apply(row)) == 0);
    }
}
