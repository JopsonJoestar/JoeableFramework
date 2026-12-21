package com.joeableframework.ecwms.modules.rule.engine;

import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleStepParam;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 各步骤比较结果按顺序逐项比较。缺失值始终最后，排序原因与计算键同源。 */
public final class Rank implements Comparable<Rank> {

    private final List<BigDecimal> keys = new ArrayList<>();
    private final List<String> details = new ArrayList<>();

    public void prefer(RuleStepParam step, boolean preferred) {
        keys.add(preferred ? BigDecimal.ZERO : BigDecimal.ONE);
        details.add(step.getRuleCode().name() + "=" + (preferred ? "YES" : "NO"));
    }

    public void zone(RuleStepParam step, WareBin bin) {
        if ("PREFER".equals(step.getRuleParams().get("mode"))) {
            prefer(step, ((List<?>) step.getRuleParams().get("wareZoneIds")).contains(bin.getWareZoneId()));
        }
    }

    public void order(RuleStepParam step, Number number, String display) {
        BigDecimal value = number == null ? null : new BigDecimal(number.toString());
        boolean desc = "DESCENDING".equals(step.getRuleParams().get("direction"));
        keys.add(value != null && desc ? value.negate() : value);
        details.add(step.getRuleCode().name() + "=" + (value == null ? "—" : display) + (desc ? " ↓" : " ↑"));
    }

    public void date(RuleStepParam step, LocalDate value) {
        order(step, value == null ? null : value.toEpochDay(), String.valueOf(value));
    }

    public void time(RuleStepParam step, LocalDateTime value) {
        order(step, value == null ? null : BigDecimal.valueOf(value.toLocalDate().toEpochDay())
                .multiply(BigDecimal.valueOf(86_400_000_000_000L)).add(BigDecimal.valueOf(value.toLocalTime().toNanoOfDay())),
                String.valueOf(value));
    }

    public void more(RuleStepParam step, BigDecimal value) {
        keys.add(value.negate());
        details.add(step.getRuleCode().name() + "=" + value.stripTrailingZeros().toPlainString() + " ↓");
    }

    public List<String> details() {
        return List.copyOf(details);
    }

    @Override
    public int compareTo(Rank other) {
        Comparator<BigDecimal> compare = Comparator.nullsLast(BigDecimal::compareTo);
        for (int i = 0; i < keys.size(); i++) {
            int diff = compare.compare(keys.get(i), other.keys.get(i));
            if (diff != 0) {
                return diff;
            }
        }
        return 0;
    }
}
