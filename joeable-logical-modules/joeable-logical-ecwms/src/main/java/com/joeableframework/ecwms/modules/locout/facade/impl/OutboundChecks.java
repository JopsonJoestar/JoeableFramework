package com.joeableframework.ecwms.modules.locout.facade.impl;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;

import java.util.Objects;

final class OutboundChecks {

    private OutboundChecks() {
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
        return new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "出库单据不存在");
    }
}
