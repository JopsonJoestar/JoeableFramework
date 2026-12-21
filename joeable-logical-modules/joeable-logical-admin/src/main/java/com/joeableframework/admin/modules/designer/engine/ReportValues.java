package com.joeableframework.admin.modules.designer.engine;

import cn.hutool.core.util.EnumUtil;

import com.joeableframework.admin.modules.designer.domain.enums.ReportDataTypeEnum;

import com.joeableframework.core.exception.BusinessException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

public final class ReportValues {
    private ReportValues() {}

    public static Object path(Object source, String path) {
        if (path == null || path.isBlank()) return source;
        if (!path.matches("[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*|\\[\\d{1,5}\\])*")) {
            throw new ReportException("数据取值路径无效：" + path);
        }
        Object value = source;
        for (String part : path.replace("[", ".").replace("]", "").split("\\.")) {
            if (value == null) return null;
            if (value instanceof Map<?, ?> map && map.containsKey(part)) value = map.get(part);
            else if (value instanceof List<?> list && part.matches("\\d+")
                    && Integer.parseInt(part) < list.size()) value = list.get(Integer.parseInt(part));
            else throw new ReportException("数据中不存在字段路径：" + path);
        }
        return value;
    }

    public static Object typed(Object value, String type) {
        try {
            var dataType = EnumUtil.getBy(ReportDataTypeEnum::getCode, type);
            if (dataType == null) throw new IllegalArgumentException("未知数据类型");
            if (value == null || value instanceof String text && text.isBlank()
                    && dataType != ReportDataTypeEnum.STRING_ARRAY && dataType != ReportDataTypeEnum.DECIMAL_ARRAY) return null;
            return switch (dataType) {
                case STRING_ARRAY, DECIMAL_ARRAY -> {
                    if (!(value instanceof List<?> list) || list.size() > 1000) throw new IllegalArgumentException("数组最多 1000 项");
                    yield list.stream().map(item -> {
                        if (item == null || item instanceof String text && text.isBlank()
                                || (dataType == ReportDataTypeEnum.STRING_ARRAY ? !(item instanceof String) : !(item instanceof String || item instanceof Number))) {
                            throw new IllegalArgumentException("数组元素类型无效");
                        }
                        return typed(item, dataType == ReportDataTypeEnum.STRING_ARRAY ? ReportDataTypeEnum.STRING.getCode() : ReportDataTypeEnum.DECIMAL.getCode());
                    }).toList();
                }
                case STRING -> {
                    if (!(value instanceof String || value instanceof Number || value instanceof Boolean)) {
                        throw new IllegalArgumentException("必须是标量");
                    }
                    String text = value.toString();
                    if (text.length() > 10000) throw new IllegalArgumentException("文字过长");
                    yield text;
                }
                case INTEGER -> new BigDecimal(value.toString()).toBigIntegerExact();
                case DECIMAL -> new BigDecimal(value.toString());
                case BOOLEAN -> {
                    if (!List.of("true", "false").contains(value.toString())) throw new IllegalArgumentException("必须是布尔值");
                    yield Boolean.valueOf(value.toString());
                }
                case DATE -> LocalDate.parse(value.toString()).toString();
                case DATETIME -> LocalDateTime.parse(value.toString().replace(' ', 'T')).toString();
                default -> throw new IllegalArgumentException("未知数据类型");
            };
        } catch (RuntimeException ex) {
            throw new ReportException("数据类型 " + type + " 校验失败", ex);
        }
    }

    public static void required(Object value, boolean required, String name) {
        require(!required || value != null && (!(value instanceof List<?> list) || !list.isEmpty()), "必填参数未填写：" + name);
    }

    // JSON 数字经数据库或浏览器处理会丢精度，参数按十进制字符串保存和传输。
    public static Object stored(Object value) {
        if (value instanceof Number number) return new BigDecimal(number.toString()).stripTrailingZeros().toPlainString();
        if (value instanceof List<?> list) return list.stream().map(ReportValues::stored).toList();
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, item) -> result.put(key.toString(), stored(item)));
            return result;
        }
        return value;
    }
}
