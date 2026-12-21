package com.joeableframework.ecwms.modules.locin.facade.impl;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;

import java.util.Objects;

final class InboundChecks {

    private InboundChecks() {
    }

    static void draft(LocinStatusEnum status) {
        if (status != LocinStatusEnum.DRAFT) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅暂存单据允许此操作");
        }
    }

    static void version(Long expected, Long actual) {
        if (!Objects.equals(expected, actual)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    static void saved(boolean success) {
        if (!success) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
    }

    static void updated(boolean success) {
        if (!success) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    static BusinessException missing() {
        return new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "入库单据不存在");
    }
}
