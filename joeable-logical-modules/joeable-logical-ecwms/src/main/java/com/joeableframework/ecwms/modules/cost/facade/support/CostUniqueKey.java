package com.joeableframework.ecwms.modules.cost.facade.support;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import org.springframework.dao.DuplicateKeyException;

import java.sql.SQLException;
import java.util.function.BooleanSupplier;
import java.util.regex.Pattern;

public final class CostUniqueKey {

    private static final Pattern KEY = Pattern.compile("for key '(?:\\w+\\.)*(\\w+)'\\z");

    private CostUniqueKey() {
    }

    public static void saveUnique(String index, BooleanSupplier save) {
        try {
            if (!save.getAsBoolean()) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
            }
        } catch (DuplicateKeyException failure) {
            if (failure.getMostSpecificCause() instanceof SQLException sql
                    && sql.getErrorCode() == 1062 && sql.getMessage() != null) {
                var match = KEY.matcher(sql.getMessage());
                if (match.find() && index.equals(match.group(1))) {
                    throw new BusinessException(ResultCode.DUPLICATE_RECORD, "编号或版本已占用");
                }
            }
            throw failure;
        }
    }
}
