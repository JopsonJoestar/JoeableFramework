package com.joeableframework.ecwms.modules.rule.engine.wave;

import cn.hutool.core.util.StrUtil;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.OrderSample;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleSimulateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleRow;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleTrial;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.WaveGroup;
import com.joeableframework.ecwms.modules.rule.engine.Rank;
import com.joeableframework.ecwms.modules.rule.engine.RuleMatch;
import com.joeableframework.ecwms.modules.rule.engine.RuleSchedule;
import com.joeableframework.ecwms.modules.rule.engine.TrialReport;
import lombok.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/** 按订单逐一选规则，固定分组在任何配置下都不可跨越。 */
@Component
public class WaveRuleEngine {

    @Value
    private static class Bucket {
        RuleRow rule;
        String entruster;
        String carrier;
        Boolean bonded;
        Map<String, String> attributes;
    }

    @Value
    private static class RankedOrder {
        String number;
        Rank rank;
    }

    public RuleTrial compute(List<RuleRow> rules, RuleSimulateParam input, ZonedDateTime now, Consumer<RuleRow> prepare) {
        var orders = Objects.requireNonNullElse(input.getOrders(), List.<OrderSample>of());
        var report = new TrialReport(BigDecimal.valueOf(orders.size()));
        var batches = new LinkedHashMap<Bucket, List<RankedOrder>>();
        var prepared = new HashSet<RuleRow>();
        var seen = new HashSet<String>();
        if (input.getDraft() != null) {
            addRule(rules.getFirst(), prepare, prepared, report, now);
        }
        for (var order : orders) {
            var number = order.getOrderNo();
            if (!seen.add(number)) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "订单号不能重复");
            }
            if (!order.getAudited() || order.getGrouped()) {
                report.reject(number, null, order.getGrouped() ? "GROUPED" : "AUDIT");
                continue;
            }
            var rule = RuleMatch.select(rules, input.getWarehouseId(), order.getEntrusterId(), null,
                    order.getCarrierId()).orElse(null);
            if (rule == null) {
                report.reject(number, null, "UNMATCHED");
                continue;
            }
            addRule(rule, prepare, prepared, report, now);
            var attributes = new LinkedHashMap<String, String>();
            var rank = new Rank();
            String reason = classify(rule, order, rank, attributes);
            if (reason != null) {
                report.reject(number, null, reason);
                continue;
            }
            var bucket = new Bucket(rule, order.getEntrusterId(), order.getCarrierId(), order.getBonded(), attributes);
            batches.computeIfAbsent(bucket, k -> new ArrayList<>()).add(new RankedOrder(number, rank));
            report.accept(number, null, BigDecimal.ONE, rank.details());
        }
        batches.forEach((bucket, rows) -> split(bucket, rows, report));
        return report.result();
    }

    private void addRule(RuleRow rule, Consumer<RuleRow> prepare, Set<RuleRow> prepared,
                         TrialReport report, ZonedDateTime now) {
        if (prepared.add(rule)) {
            prepare.accept(rule);
            report.snapshot(rule);
            report.schedule(RuleSchedule.preview(rule.getCronExpression(), now));
        }
    }

    private String classify(RuleRow rule, OrderSample row, Rank rank, Map<String, String> attributes) {
        for (var step : rule.getItems()) {
            if (!step.getEnabled()) {
                continue;
            }
            var params = step.getRuleParams();
            var code = step.getRuleCode();
            switch (code) {
                case WINDOW -> {
                    var start = LocalTime.parse((String) params.get("start"));
                    var end = LocalTime.parse((String) params.get("end"));
                    var time = row.getCreated().toLocalTime();
                    boolean inside = start.isBefore(end) ? !time.isBefore(start) && time.isBefore(end)
                            : !time.isBefore(start) || time.isBefore(end);
                    if (!inside) {
                        return "WINDOW";
                    }
                }
                case PLATFORM, TYPE, EXPRESS, CONSIGNEE, VEHICLE -> {
                    String value = switch (code) {
                        case PLATFORM -> row.getPlatform();
                        case TYPE -> row.getLocoutType().getCode();
                        case EXPRESS -> row.getExpress();
                        case CONSIGNEE -> row.getConsignee();
                        default -> row.getVehicle();
                    };
                    if (StrUtil.isBlank(value) || params.get("values") instanceof List<?> accepted
                            && !accepted.isEmpty() && !accepted.contains(value)) {
                        return code.name();
                    }
                    if (!Boolean.FALSE.equals(params.get("group"))) {
                        attributes.put(code.name(), value);
                    }
                }
                case CREATED -> rank.time(step, row.getCreated());
                case SENDING -> rank.time(step, row.getSending());
                case DELIVERY -> rank.time(step, row.getDelivery());
                default -> throw new BusinessException(ResultCode.INVALID_ARGUMENT, "不支持该组波步骤");
            }
        }
        return null;
    }

    private void split(Bucket bucket, List<RankedOrder> rows, TrialReport report) {
        rows.sort(Comparator.comparing(RankedOrder::getRank).thenComparing(RankedOrder::getNumber));
        int max = Math.min(rows.size(), Objects.requireNonNullElse(bucket.rule.getMaxOrderCount(), rows.size()));
        for (int i = 0; i < rows.size(); i += max) {
            var numbers = rows.subList(i, Math.min(i + max, rows.size())).stream().map(RankedOrder::getNumber).toList();
            report.group(new WaveGroup(bucket.rule.getRuleName(), bucket.entruster, bucket.carrier, bucket.bonded,
                    bucket.attributes, numbers));
        }
    }
}
