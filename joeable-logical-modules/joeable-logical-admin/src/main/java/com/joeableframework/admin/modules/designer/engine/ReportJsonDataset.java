package com.joeableframework.admin.modules.designer.engine;

import com.joeableframework.admin.modules.designer.domain.enums.ReportDataTypeEnum;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportDatasetCommands;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.core.exception.BusinessException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

/** 静态数据不执行脚本，原文直接交给服务端解析以保留数字精度。 */
public final class ReportJsonDataset {
    public static final String CODE = "designer.static-json";
    public static final int MAX_BYTES = 1024 * 1024;
    private static final ObjectMapper JSON = tools.jackson.databind.json.JsonMapper.builder()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS, DeserializationFeature.USE_BIG_INTEGER_FOR_INTS,
                    DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(tools.jackson.core.StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
    private ReportJsonDataset() {}

    public static boolean matches(ReportDefinition.Dataset dataset) { return CODE.equals(dataset.getProviderCode()); }

    public static List<Map<String, Object>> rows(ReportDefinition.Dataset dataset) {
        require(dataset.getConfig() != null, "数据集配置不能为空");
        Object text = dataset.getConfig().get("jsonText");
        require(text instanceof String && ((String) text).getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES,
                "静态 JSON 原文不能为空或超过 1 MiB");
        Object raw;
        try { raw = JSON.readValue((String) text, Object.class); }
        catch (JacksonException ex) {
            var location = ex.getLocation();
            throw new ReportException("JSON 格式错误" + (location == null ? "" : "：第 " + location.getLineNr() + " 行，第 " + location.getColumnNr() + " 列"));
        }
        Object selected = ReportValues.path(raw, Objects.toString(dataset.getConfig().get("resultPath"), ""));
        return records(selected, "JSON");
    }

    public static List<Map<String, Object>> records(Object selected, String source) {
        List<?> values = selected instanceof List<?> list ? list : selected instanceof Map<?, ?> map ? List.of(map) : null;
        require(values != null && values.size() <= ReportDefinitionValidator.MAX_DATA_ROWS, source + " 数据路径必须指向对象或不超过 10000 行的对象数组");
        List<Map<String, Object>> result = new ArrayList<>();
        Set<String> fields = new HashSet<>();
        for (int i = 0; i < values.size(); i++) {
            require(values.get(i) instanceof Map<?, ?>, source + " 第 " + (i + 1) + " 条记录必须是对象");
            Map<String, Object> row = new LinkedHashMap<>();
            for (var entry : ((Map<?, ?>) values.get(i)).entrySet()) {
                String key = entry.getKey().toString();
                require(key.matches("[A-Za-z_][A-Za-z0-9_]{0,49}") && !Set.of("__proto__", "constructor", "prototype").contains(key), source + " 字段名无效：" + key);
                Object value = entry.getValue();
                require(value == null || value instanceof String || value instanceof Number || value instanceof Boolean,
                        source + " 第 " + (i + 1) + " 条记录的 " + key + " 必须是标量，请检查数据路径");
                fields.add(key);
                require(fields.size() <= 200, source + " 字段不能超过 200 个");
                row.put(key, value);
            }
            result.add(row);
        }
        return result;
    }

    public static ReportDatasetCommands.Description describe(ReportDefinition.Dataset dataset) {
        return describeRows(rows(dataset));
    }

    public static ReportDatasetCommands.Description describeRows(List<Map<String, Object>> rows) {
        Map<String, Set<String>> types = new LinkedHashMap<>();
        for (var row : rows) row.forEach((key, value) -> {
            var candidates = types.computeIfAbsent(key, ignored -> new LinkedHashSet<>());
            if (value != null) candidates.add(value instanceof Number ? ReportDataTypeEnum.DECIMAL.getCode() : value instanceof Boolean ? ReportDataTypeEnum.BOOLEAN.getCode() : ReportDataTypeEnum.STRING.getCode());
        });
        List<ReportDefinition.Field> fields = new ArrayList<>();
        List<String> conflicts = new ArrayList<>();
        types.forEach((key, candidates) -> {
            var field = new ReportDefinition.Field();
            field.setFieldCode(key); field.setFieldName(key);
            field.setDataType(candidates.size() == 1 ? candidates.iterator().next() : ReportDataTypeEnum.STRING.getCode());
            if (candidates.size() > 1) conflicts.add(key);
            fields.add(field);
        });
        return new ReportDatasetCommands.Description(fields, List.of(), conflicts, rows.size());
    }

    public static void validate(ReportDefinition.Dataset dataset) {
        require(dataset.getParams().isEmpty(), "静态 JSON 不支持查询参数");
        var rows = rows(dataset);
        for (var field : dataset.getFields()) {
            require(field.getFieldCode().matches("[A-Za-z_][A-Za-z0-9_]{0,49}"), "JSON 字段编码必须是单个字段名");
            require(!Set.of("__proto__", "constructor", "prototype").contains(field.getFieldCode()), "JSON 字段名无效");
            try {
                for (int i = 0; i < rows.size(); i++) value(rows.get(i), field, i);
            } catch (BusinessException error) {
                throw new ReportValidationException(error, "dataset", null, null, dataset.getSysReportDatasetId(), "fields", field.getSysReportDatasetFieldId());
            }
        }
    }

    public static Object value(Map<?, ?> row, ReportDefinition.Field field, int index) {
        try { return ReportValues.typed(row.get(field.getFieldCode()), field.getDataType()); }
        catch (BusinessException ex) { throw new ReportException("JSON 第 " + (index + 1) + " 条记录，字段 " + field.getFieldCode() + "：" + ex.getMessage()); }
    }
}
