package com.joeableframework.admin.modules.designer.engine;

import com.googlecode.aviator.AviatorEvaluator;
import com.googlecode.aviator.AviatorEvaluatorInstance;
import com.googlecode.aviator.Expression;
import com.googlecode.aviator.Feature;
import com.googlecode.aviator.Options;
import com.googlecode.aviator.runtime.function.AbstractFunction;
import com.googlecode.aviator.runtime.type.AviatorObject;
import com.googlecode.aviator.runtime.type.AviatorRuntimeJavaType;
import com.joeableframework.core.exception.BusinessException;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.AbstractMap;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class ReportExpressions {
    private static final Set<String> FUNCTIONS = Set.of("ROWNO", "SUM", "AVG", "COUNT", "MIN", "MAX", "ROUND", "ABS",
            "string.length", "string.contains", "string.startsWith", "string.endsWith", "string.substring");
    private static final Set<String> VARIABLES = Set.of("row", "params", "group", "data", "cells", "value");
    private final AviatorEvaluatorInstance evaluator;

    public ReportExpressions() {
        evaluator = AviatorEvaluator.newInstance();
        evaluator.enableSandboxMode();
        evaluator.setOption(Options.FEATURE_SET, Set.<Feature>of());
        evaluator.setOption(Options.EVAL_TIMEOUT_MS, 100L);
        evaluator.setOption(Options.ALWAYS_PARSE_FLOATING_POINT_NUMBER_INTO_DECIMAL, true);
        evaluator.setOption(Options.ALWAYS_PARSE_INTEGRAL_NUMBER_INTO_DECIMAL, true);
        evaluator.setOption(Options.MATH_CONTEXT, MathContext.DECIMAL128);
        evaluator.setOption(Options.NIL_WHEN_PROPERTY_NOT_FOUND, false);
        evaluator.addFunction(new AbstractFunction() {
            @Override public String getName() { return "ROWNO"; }
            @Override public AviatorObject call(Map<String, Object> env) {
                Object index = env.get("recordNumber");
                if (index == null) throw new IllegalArgumentException("序号只能用于纵向明细区域");
                return AviatorRuntimeJavaType.valueOf(index);
            }
        });
        for (String name : List.of("SUM", "AVG", "COUNT", "MIN", "MAX", "ABS")) {
            evaluator.addFunction(new AbstractFunction() {
                @Override public String getName() { return name; }
                @Override public AviatorObject call(Map<String, Object> env, AviatorObject arg) {
                    Object value = arg.getValue(env);
                    Collection<?> values = value instanceof Collection<?> collection ? collection
                            : value == null ? List.of() : List.of(value);
                    if ("COUNT".equals(name)) return AviatorRuntimeJavaType.valueOf(BigDecimal.valueOf(values.size()));
                    List<BigDecimal> numbers = values.stream().filter(v -> v != null).map(ReportExpressions::decimal).toList();
                    BigDecimal sum = numbers.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
                    Object result = switch (name) {
                        case "SUM" -> sum;
                        case "AVG" -> numbers.isEmpty() ? null : sum.divide(BigDecimal.valueOf(numbers.size()), MathContext.DECIMAL128);
                        case "MIN" -> numbers.stream().min(BigDecimal::compareTo).orElse(null);
                        case "MAX" -> numbers.stream().max(BigDecimal::compareTo).orElse(null);
                        case "ABS" -> numbers.isEmpty() ? null : numbers.get(0).abs();
                        default -> throw new IllegalStateException("未知汇总函数");
                    };
                    return AviatorRuntimeJavaType.valueOf(result);
                }
            });
        }
        evaluator.addFunction(new AbstractFunction() {
            @Override public String getName() { return "ROUND"; }
            @Override public AviatorObject call(Map<String, Object> env, AviatorObject value, AviatorObject scale) {
                int places = decimal(scale.getValue(env)).intValueExact();
                if (places < 0 || places > 16) throw new IllegalArgumentException("小数位必须在 0 至 16 之间");
                return AviatorRuntimeJavaType.valueOf(decimal(value.getValue(env)).setScale(places, RoundingMode.HALF_UP));
            }
        });
    }

    public Expression validate(String text) {
        if (text == null || text.isBlank() || text.length() > 2000) throw new ReportException("表达式不能为空或超过 2000 字");
        try {
            Expression expression = evaluator.compile(text, false);
            if (!FUNCTIONS.containsAll(expression.getFunctionNames())) throw new ReportException("表达式包含未开放的函数");
            if (!VARIABLES.containsAll(expression.getVariableNames())) throw new ReportException("表达式只能引用行、参数、数据、汇总和单元格");
            return expression;
        } catch (BusinessException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new ReportException("表达式语法无效：" + ex.getMessage());
        }
    }

    public Object evaluate(String text, Map<String, Object> environment, String location) {
        return evaluate(validate(text), environment, location);
    }

    public Object evaluate(Expression expression, Map<String, Object> environment, String location) {
        try {
            Map<String, Object> checked = new HashMap<>(environment);
            checked.replaceAll((key, value) -> value instanceof Map<?, ?> map ? new ReferenceMap(map) : value);
            Object result = expression.execute(checked);
            if (result instanceof Double d && !Double.isFinite(d) || result instanceof Float f && !Float.isFinite(f)) {
                throw new IllegalArgumentException("计算结果不是有限数值");
            }
            return result;
        } catch (RuntimeException ex) {
            throw new ReportException("报表计算失败（" + location + "）：" + ex.getMessage());
        }
    }

    private static final class ReferenceMap extends AbstractMap<String, Object> {
        private final Map<?, ?> source;
        private ReferenceMap(Map<?, ?> source) { this.source = source; }
        @Override public Object get(Object key) {
            if (!source.containsKey(key)) throw new IllegalArgumentException("表达式引用的字段不存在：" + key);
            Object value = source.get(key);
            return value instanceof Map<?, ?> map ? new ReferenceMap(map) : value;
        }
        @Override public boolean containsKey(Object key) { return source.containsKey(key); }
        @Override public Set<Entry<String, Object>> entrySet() {
            Set<Entry<String, Object>> entries = new LinkedHashSet<>();
            source.forEach((key, value) -> entries.add(new SimpleImmutableEntry<>(key.toString(), get(key))));
            return entries;
        }
    }

    public static BigDecimal decimal(Object value) {
        if (value instanceof BigDecimal decimal) return decimal;
        if (value == null) throw new IllegalArgumentException("数值不能为空");
        return new BigDecimal(value.toString());
    }
}
