package com.joeableframework.ecwms.modules.locout.facade.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.WaveStatusEnum;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobWaveService;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/** 只跟踪拣货阶段。已拣齐的作业后续分批复核、装车不重置波次完成时间。 */
@Component
@RequiredArgsConstructor
class LocoutWaveProgress {

    private final ILocoutJobWaveService locoutJobWaveService;
    private final ILocoutJobService locoutJobService;

    void refresh(String waveId) {
        var wave = locoutJobWaveService.getOptById(waveId)
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE, "拣货波次不存在"));
        if (wave.getWaveStatus() == WaveStatusEnum.DRAFT || wave.getWaveStatus() == WaveStatusEnum.VOID) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "拣货波次尚未审核或已作废");
        }
        var jobs = locoutJobService.list(Wrappers.<LocoutJob>lambdaQuery()
                .select(LocoutJob::getLocoutStatus)
                .eq(LocoutJob::getLocoutJobWaveId, waveId).ne(LocoutJob::getLocoutStatus, LocoutStatusEnum.VOID));
        var status = status(jobs);
        if (status == wave.getWaveStatus()) {
            return;
        }
        var operator = SecurityUtil.requireLoginUser().getSysUserId();
        var now = LocalDateTime.now();
        if (status == WaveStatusEnum.AUDITED) {
            wave.setStartId(null);
            wave.setStartTime(null);
        } else if (wave.getStartTime() == null) {
            wave.setStartId(operator);
            wave.setStartTime(now);
        }
        wave.setWaveStatus(status);
        wave.setFinishId(status == WaveStatusEnum.PICKED ? operator : null);
        wave.setFinishTime(status == WaveStatusEnum.PICKED ? now : null);
        if (!locoutJobWaveService.updateById(wave)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    static WaveStatusEnum status(List<LocoutJob> jobs) {
        boolean started = false;
        boolean finished = !jobs.isEmpty();
        for (var job : jobs) {
            switch (job.getLocoutStatus()) {
                case ALLOCATED -> finished = false;
                case PICKING -> {
                    started = true;
                    finished = false;
                }
                case PICKED, REVIEWING, REVIEWED, LOADING, LOADED -> started = true;
                default -> throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "波次内存在未排齐计划的作业");
            }
        }
        if (finished) {
            return WaveStatusEnum.PICKED;
        }
        return started ? WaveStatusEnum.PICKING : WaveStatusEnum.AUDITED;
    }
}
