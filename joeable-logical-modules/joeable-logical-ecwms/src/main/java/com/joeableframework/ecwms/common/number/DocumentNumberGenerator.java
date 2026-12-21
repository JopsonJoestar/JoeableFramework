package com.joeableframework.ecwms.common.number;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Function;

/** 依赖调用方持有仓库行锁，各业务表的历史单号独立递增。 */
public final class DocumentNumberGenerator {

    private DocumentNumberGenerator() {
    }

    public static String next(String kind, String warehouseCode, String timeZone, Function<String, String> latest) {
        var day = LocalDate.now(ZoneId.of(timeZone)).format(DateTimeFormatter.BASIC_ISO_DATE);
        String prefix = kind + "-" + warehouseCode + "-" + day + "-";
        String previous = latest.apply(prefix);
        int next = previous == null ? 1 : Integer.parseInt(previous.substring(prefix.length())) + 1;
        if (next > 999999) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "当前仓库今日单号已用完");
        }
        return prefix + String.format(Locale.ROOT, "%06d", next);
    }
}
