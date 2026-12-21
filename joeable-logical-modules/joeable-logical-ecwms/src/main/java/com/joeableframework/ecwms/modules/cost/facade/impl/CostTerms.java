package com.joeableframework.ecwms.modules.cost.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
class CostTerms {

    private static final Pattern KEY = Pattern.compile("for key '(?:\\w+\\.)*(\\w+)'\\z");

    private final IWarehouseService warehouseService;

    Map<String, String> warehouseNames(List<String> warehouseIds) {
        if (warehouseIds.isEmpty()) {
            return Map.of();
        }
        return warehouseService.list(Wrappers.<Warehouse>lambdaQuery()
                        .select(Warehouse::getWarehouseId, Warehouse::getWarehouseName)
                        .in(Warehouse::getWarehouseId, warehouseIds))
                .stream().collect(Collectors.toMap(Warehouse::getWarehouseId, Warehouse::getWarehouseName));
    }

    static void checkDates(LocalDateTime start, LocalDateTime end) {
        if (end != null && !end.isAfter(start)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "截止日必须晚于生效日，且不包含截止日");
        }
    }

    static void saveUnique(String index, BooleanSupplier save) {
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
