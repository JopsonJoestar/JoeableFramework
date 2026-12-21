package com.joeableframework.ecwms.modules.locout.service;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobPickItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobReviewItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutLoadItem;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** 子行按计划、实拣、复核、实装逐级回算，撤销后不依赖旧状态做递减。 */
public final class LocoutTaskProgress {

    private LocoutTaskProgress() {
    }

    static <T> BigDecimal sum(List<T> rows, Function<T, BigDecimal> field) {
        return rows.stream().map(field).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    static boolean review(LocoutJobReviewItem review, List<LocoutLoadItem> loads) {
        var before = review.getLoadQty();
        var previous = review.getLocoutStatus();
        review.setLoadQty(sum(loads, LocoutLoadItem::getLoadQty));
        review.setLoadPiece(sum(loads, LocoutLoadItem::getLoadPiece));
        review.setLoadVolume(sum(loads, LocoutLoadItem::getLoadVolume));
        review.setLoadNetWeight(sum(loads, LocoutLoadItem::getLoadNetWeight));
        review.setLoadGrossWeight(sum(loads, LocoutLoadItem::getLoadGrossWeight));
        review.setLoadArea(sum(loads, LocoutLoadItem::getLoadArea));
        var qty = review.getReviewQty();
        review.setLocoutStatus(status(qty, qty, qty, qty, review.getLoadQty()));
        return previous != review.getLocoutStatus() || changed(before, review.getLoadQty());
    }

    static boolean pick(LocoutJobPickItem pick, List<LocoutJobReviewItem> reviews) {
        var before = pick.getReviewQty();
        var previous = pick.getLocoutStatus();
        pick.setReviewQty(sum(reviews, LocoutJobReviewItem::getReviewQty));
        pick.setReviewPiece(sum(reviews, LocoutJobReviewItem::getReviewPiece));
        pick.setReviewVolume(sum(reviews, LocoutJobReviewItem::getReviewVolume));
        pick.setReviewNetWeight(sum(reviews, LocoutJobReviewItem::getReviewNetWeight));
        pick.setReviewGrossWeight(sum(reviews, LocoutJobReviewItem::getReviewGrossWeight));
        pick.setReviewArea(sum(reviews, LocoutJobReviewItem::getReviewArea));
        var picked = Objects.requireNonNullElse(pick.getPickQty(), BigDecimal.ZERO);
        pick.setLocoutStatus(status(pick.getPlanQty(), pick.getPlanQty(), picked, pick.getReviewQty(),
                sum(reviews, LocoutJobReviewItem::getLoadQty)));
        return previous != pick.getLocoutStatus() || changed(before, pick.getReviewQty());
    }

    static boolean task(LocoutJobTaskItem task, List<LocoutJobPickItem> picks, List<LocoutJobReviewItem> reviews) {
        var previous = task.getLocoutStatus();
        var planned = task.getPlanQty();
        var piece = task.getPlanPiece();
        var volume = task.getPlanVolume();
        var net = task.getPlanNetWeight();
        var gross = task.getPlanGrossWeight();
        var picked = task.getPickQty();
        var reviewed = task.getReviewQty();
        var loaded = task.getLoadQty();
        task.setPlanQty(sum(picks, LocoutJobPickItem::getPlanQty));
        task.setPlanPiece(sum(picks, LocoutJobPickItem::getPlanPiece));
        task.setPlanVolume(sum(picks, LocoutJobPickItem::getPlanVolume));
        task.setPlanNetWeight(sum(picks, LocoutJobPickItem::getPlanNetWeight));
        task.setPlanGrossWeight(sum(picks, LocoutJobPickItem::getPlanGrossWeight));
        task.setPickQty(sum(picks, LocoutJobPickItem::getPickQty));
        task.setPickPiece(sum(picks, LocoutJobPickItem::getPickPiece));
        task.setPickVolume(sum(picks, LocoutJobPickItem::getPickVolume));
        task.setPickNetWeight(sum(picks, LocoutJobPickItem::getPickNetWeight));
        task.setPickGrossWeight(sum(picks, LocoutJobPickItem::getPickGrossWeight));
        task.setReviewQty(sum(reviews, LocoutJobReviewItem::getReviewQty));
        task.setReviewPiece(sum(reviews, LocoutJobReviewItem::getReviewPiece));
        task.setReviewVolume(sum(reviews, LocoutJobReviewItem::getReviewVolume));
        task.setReviewNetWeight(sum(reviews, LocoutJobReviewItem::getReviewNetWeight));
        task.setReviewGrossWeight(sum(reviews, LocoutJobReviewItem::getReviewGrossWeight));
        task.setLoadQty(sum(reviews, LocoutJobReviewItem::getLoadQty));
        task.setLoadPiece(sum(reviews, LocoutJobReviewItem::getLoadPiece));
        task.setLoadVolume(sum(reviews, LocoutJobReviewItem::getLoadVolume));
        task.setLoadNetWeight(sum(reviews, LocoutJobReviewItem::getLoadNetWeight));
        task.setLoadGrossWeight(sum(reviews, LocoutJobReviewItem::getLoadGrossWeight));
        if (task.getPlanQty().signum() > 0 && task.getPlanQty().compareTo(task.getTaskQty()) != 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "作业任务明细必须足额安排拣货计划");
        }
        task.setLocoutStatus(status(task.getTaskQty(), task.getPlanQty(), task.getPickQty(), task.getReviewQty(), task.getLoadQty()));
        return previous != task.getLocoutStatus() || changed(planned, task.getPlanQty())
                || changed(piece, task.getPlanPiece()) || changed(volume, task.getPlanVolume())
                || changed(net, task.getPlanNetWeight()) || changed(gross, task.getPlanGrossWeight())
                || changed(picked, task.getPickQty())
                || changed(reviewed, task.getReviewQty()) || changed(loaded, task.getLoadQty());
    }

    // 避免重算同一作业时推进其他未选任务的版本。新建行未执行的数量可为空。
    private static boolean changed(BigDecimal previous, BigDecimal next) {
        return Objects.requireNonNullElse(previous, BigDecimal.ZERO).compareTo(next) != 0;
    }

    static LocoutStatusEnum status(BigDecimal required, BigDecimal planned, BigDecimal picked,
                                   BigDecimal reviewed, BigDecimal loaded) {
        if (required.signum() <= 0 || planned.compareTo(required) > 0 || picked.compareTo(planned) > 0
                || reviewed.compareTo(picked) > 0 || loaded.compareTo(reviewed) > 0 || loaded.signum() < 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "出库计划、拣货、复核或实装累计量不符");
        }
        if (loaded.signum() > 0) {
            return loaded.compareTo(required) == 0 ? LocoutStatusEnum.LOADED : LocoutStatusEnum.LOADING;
        }
        if (reviewed.signum() > 0) {
            return reviewed.compareTo(required) == 0 ? LocoutStatusEnum.REVIEWED : LocoutStatusEnum.REVIEWING;
        }
        if (picked.signum() > 0) {
            return picked.compareTo(required) == 0 ? LocoutStatusEnum.PICKED : LocoutStatusEnum.PICKING;
        }
        if (planned.signum() > 0) {
            return planned.compareTo(required) == 0 ? LocoutStatusEnum.ALLOCATED : LocoutStatusEnum.ALLOCATING;
        }
        return LocoutStatusEnum.AUDITED;
    }
}
