package com.joeableframework.admin.modules.designer.application;

import com.joeableframework.admin.modules.designer.domain.dto.record.ReportRuntime;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.admin.modules.designer.engine.ReportValues;
import java.util.*;
import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

public final class ReportRuntimeParameters {
    private ReportRuntimeParameters() {}

    public static List<ReportRuntime.Parameter> definitions(ReportDefinition definition) {
        Map<String, ReportRuntime.Parameter> merged = new LinkedHashMap<>();
        Map<String, String> owners = new HashMap<>();
        for (var dataset : definition.getDatasets()) {
            for (var param : dataset.getParams()) {
                Object defaults = ReportValues.stored(ReportValues.typed(param.getDefaultValue(), param.getDataType()));
                var previous = merged.get(param.getParamCode());
                if (previous != null) {
                    require(previous.dataType().equals(param.getDataType())
                            && Objects.equals(previous.defaultValue(), defaults)
                            && previous.controlType().equals(param.getControlType())
                            && previous.control().equals(param.getControl()),
                            "同名参数定义冲突：" + param.getParamCode() + "（" + owners.get(param.getParamCode()) + "、" + dataset.getDatasetName() + "）");
                }
                merged.put(param.getParamCode(), new ReportRuntime.Parameter(param.getParamCode(),
                        previous == null ? param.getParamName() : previous.paramName(), param.getDataType(), defaults,
                        param.isRequired() || previous != null && previous.required(),
                        param.isQueryVisible() || previous != null && previous.queryVisible(), param.getControlType(), param.getControl()));
                owners.putIfAbsent(param.getParamCode(), dataset.getDatasetName());
            }
        }
        return List.copyOf(merged.values());
    }

    public static Map<String, Map<String, Object>> distribute(ReportDefinition definition, Map<String, Object> input) {
        var definitions = definitions(definition);
        require(input != null, "查询参数不能为空");
        Set<String> names = new HashSet<>();
        Map<String, Object> values = new LinkedHashMap<>();
        for (var param : definitions) {
            names.add(param.paramCode());
            Object value = ReportValues.typed(input.containsKey(param.paramCode()) ? input.get(param.paramCode()) : param.defaultValue(), param.dataType());
            ReportValues.required(value, param.required(), param.paramName());
            values.put(param.paramCode(), value);
        }
        require(names.containsAll(input.keySet()), "查询包含未声明的参数");
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        for (var dataset : definition.getDatasets()) {
            Map<String, Object> parameters = new LinkedHashMap<>();
            dataset.getParams().forEach(param -> parameters.put(param.getParamCode(), values.get(param.getParamCode())));
            result.put(dataset.getSysReportDatasetId(), parameters);
        }
        return result;
    }
}
