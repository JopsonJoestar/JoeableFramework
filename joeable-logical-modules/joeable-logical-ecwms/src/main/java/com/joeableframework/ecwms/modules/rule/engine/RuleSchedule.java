package com.joeableframework.ecwms.modules.rule.engine;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import org.springframework.scheduling.support.CronExpression;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

public final class RuleSchedule {

    private RuleSchedule() {
    }

    public static List<String> preview(String expression, ZonedDateTime now) {
        if (expression == null) {
            return List.of();
        }
        try {
            CronExpression cron = CronExpression.parse(expression);
            List<String> times = new ArrayList<>();
            ZonedDateTime next = now;
            for (int i = 0; i < 5; i++) {
                next = cron.next(next);
                if (next == null) {
                    throw new BusinessException(ResultCode.INVALID_ARGUMENT, "无法计算下次执行时间");
                }
                times.add(next.toOffsetDateTime().toString());
            }
            return times;
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请输入有效的六段定时表达式");
        }
    }
}
