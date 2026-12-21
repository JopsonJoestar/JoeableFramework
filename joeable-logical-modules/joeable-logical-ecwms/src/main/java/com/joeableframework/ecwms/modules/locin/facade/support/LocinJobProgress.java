package com.joeableframework.ecwms.modules.locin.facade.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobService;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobTaskItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Component
@RequiredArgsConstructor
public class LocinJobProgress {

    private final ILocinJobService locinJobService;
    private final ILocinJobTaskItemService locinJobTaskItemService;

    public static LocinStatusEnum taskStatus(LocinJobTaskItem task) {
        var received = Objects.requireNonNullElse(task.getActQty(), BigDecimal.ZERO);
        var stored = Objects.requireNonNullElse(task.getPutQty(), BigDecimal.ZERO);
        if (stored.signum() < 0 || received.compareTo(stored) < 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "累计上架量超过实收量");
        }
        if (!Boolean.TRUE.equals(task.getForced()) && received.compareTo(task.getTaskQty()) < 0) {
            return received.signum() == 0 ? LocinStatusEnum.AUDITED : LocinStatusEnum.RECEIVING;
        }
        if (stored.signum() == 0) {
            return LocinStatusEnum.RECEIVED;
        }
        return stored.compareTo(received) == 0 ? LocinStatusEnum.STORED : LocinStatusEnum.STORING;
    }

    public void refresh(LocinJob job) {
        var items = locinJobTaskItemService.list(Wrappers.<LocinJobTaskItem>lambdaQuery()
                .eq(LocinJobTaskItem::getLocinJobId, job.getLocinJobId()));
        var status = jobStatus(items);
        job.setLocinStatus(status);
        if (status == LocinStatusEnum.STORED) {
            if (job.getPutTime() == null) {
                job.setPutTime(LocalDateTime.now());
            }
        } else {
            job.setPutTime(null);
        }
        if (!locinJobService.updateById(job)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    static LocinStatusEnum jobStatus(List<LocinJobTaskItem> items) {
        boolean receiving = false;
        boolean started = false;
        boolean stored = false;
        boolean pending = false;
        for (var task : items) {
            var status = taskStatus(task);
            receiving |= status == LocinStatusEnum.AUDITED || status == LocinStatusEnum.RECEIVING;
            started |= status != LocinStatusEnum.AUDITED;
            stored |= status == LocinStatusEnum.STORING || status == LocinStatusEnum.STORED;
            pending |= status == LocinStatusEnum.STORING || status == LocinStatusEnum.RECEIVED
                    && task.getActQty() != null && task.getActQty().signum() > 0;
        }
        if (receiving || !started) {
            return started ? LocinStatusEnum.RECEIVING : LocinStatusEnum.AUDITED;
        }
        if (!stored) {
            return LocinStatusEnum.RECEIVED;
        }
        return pending ? LocinStatusEnum.STORING : LocinStatusEnum.STORED;
    }
}
