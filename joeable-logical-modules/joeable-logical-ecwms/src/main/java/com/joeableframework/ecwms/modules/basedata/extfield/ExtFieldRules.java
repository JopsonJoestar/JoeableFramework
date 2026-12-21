package com.joeableframework.ecwms.modules.basedata.extfield;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.DataTypeEnum;
import com.joeableframework.ecwms.common.enums.ExtControlEnum;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.ExtFieldConfig;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** 配置入口、商品与单据保存和动态筛选共用同一套类型规则。 */
@Component
@RequiredArgsConstructor
public class ExtFieldRules {

    private final JsonMapper jsonMapper;

    public List<ExtFieldOption> options(ExtFieldConfig config) {
        return config.getOptionsJson() == null ? List.of()
                : jsonMapper.readValue(config.getOptionsJson(), new TypeReference<>() {});
    }

    public void checkDefinition(ExtFieldConfig config, List<ExtFieldOption> options) {
        boolean valid = switch (config.getControlType()) {
            case INPUT, TEXTAREA, RADIO, SELECT -> config.getDataType() == DataTypeEnum.STRING;
            case NUMBER -> config.getDataType() == DataTypeEnum.INTEGER || config.getDataType() == DataTypeEnum.DECIMAL;
            case SWITCH -> config.getDataType() == DataTypeEnum.BOOLEAN;
            case DATE -> config.getDataType() == DataTypeEnum.DATE;
            case DATETIME -> config.getDataType() == DataTypeEnum.DATETIME;
        };
        if (!valid) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "数据类型和控件不匹配");
        }
        if (config.getRequired() && !config.getFormVisible()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "必填字段必须在表单显示");
        }
        boolean choices = config.getControlType() == ExtControlEnum.SELECT || config.getControlType() == ExtControlEnum.RADIO;
        if (choices != (options != null && !options.isEmpty())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "仅下拉和单选控件需要配置选项");
        }
        Set<String> codes = new HashSet<>();
        if (choices && options.stream().anyMatch(option -> !codes.add(option.getCode()))) {
            throw new BusinessException(ResultCode.DUPLICATE_ITEM, "选项编码不能重复");
        }
        if (Boolean.TRUE.equals(config.getLocked()) && options(config).stream().anyMatch(o -> !codes.contains(o.getCode()))) {
            throw new BusinessException(ResultCode.RESOURCE_LOCKED, "已使用的选项编码不能修改或删除");
        }
        config.setOptionsJson(choices ? jsonMapper.writeValueAsString(options) : null);
    }

    private Map<String, Object> values(String json) {
        if (json == null) {
            return new LinkedHashMap<>();
        }
        try {
            Map<String, Object> attributes = jsonMapper.readValue(json, new TypeReference<>() {});
            if (attributes != null) {
                return attributes;
            }
        } catch (JacksonException ignored) {
            // 不把 JSON 内容或反序列化异常暴露给请求方。
        }
        throw new BusinessException(ResultCode.INVALID_ARGUMENT, "扩展属性应为 JSON 对象");
    }

    public Map<String, Object> visible(String json, List<ExtFieldConfig> configs, Predicate<ExtFieldConfig> visible) {
        Map<String, Object> attributes = values(json);
        Set<String> keys = configs.stream().filter(visible)
                .map(ExtFieldConfig::getFieldName).collect(Collectors.toSet());
        attributes.keySet().retainAll(keys);
        return attributes;
    }

    public Map<String, Object> filters(String json, List<ExtFieldConfig> configs) {
        Map<String, Object> request = values(json);
        Map<String, Object> result = new LinkedHashMap<>();
        for (ExtFieldConfig config : configs) {
            String key = config.getFieldName();
            if (config.getQueryVisible() && request.containsKey(key)) {
                Object value = request.remove(key);
                checkValue(config, value);
                result.put(key, value);
            }
        }
        if (!request.isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "查询条件包含未配置或不可查询的扩展字段");
        }
        return result;
    }

    public List<ExtFieldConfig> merge(Sku sku, Map<String, Object> patch, List<ExtFieldConfig> configs) {
        return merge(sku.getSkuExtJson(), patch, configs, sku::setSkuExtJson);
    }

    /** 在保留历史值的前提下，仅写入当前表单获准编辑的扩展字段。 */
    public List<ExtFieldConfig> merge(String json, Map<String, Object> patch,
                                      List<ExtFieldConfig> configs, Consumer<String> setter) {
        Map<String, Object> attributes = values(json);
        Set<String> unknown = patch == null ? new HashSet<>() : new HashSet<>(patch.keySet());
        List<ExtFieldConfig> used = new ArrayList<>();
        for (ExtFieldConfig config : configs) {
            String key = config.getFieldName();
            if (config.getFormVisible() && unknown.remove(key)) {
                Object value = patch.get(key);
                if (value == null || value instanceof String text && text.isBlank()) {
                    attributes.remove(key);
                } else {
                    checkValue(config, value);
                    attributes.put(key, value);
                    if (!Boolean.TRUE.equals(config.getLocked())) {
                        used.add(config);
                    }
                }
            }
            if (config.getRequired() && attributes.get(key) == null) {
                throw new BusinessException(ResultCode.REQUIRED_ARGUMENT_MISSING, "请填写" + config.getDisplayName());
            }
        }
        if (!unknown.isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "存在未配置、已停用或不可编辑的扩展字段");
        }
        if (patch != null && !patch.isEmpty()) {
            setter.accept(attributes.isEmpty() ? null : jsonMapper.writeValueAsString(attributes));
        }
        return used;
    }

    private void checkValue(ExtFieldConfig config, Object value) {
        boolean valid;
        try {
            valid = switch (config.getDataType()) {
                case STRING -> value instanceof String text && (config.getOptionsJson() == null
                        || options(config).stream().anyMatch(o -> text.equals(o.getCode())));
                case INTEGER -> value instanceof Integer || value instanceof Long || value instanceof java.math.BigInteger;
                case DECIMAL -> value instanceof Number;
                case BOOLEAN -> value instanceof Boolean;
                case DATE -> value instanceof String text && LocalDate.parse(text).toString().equals(text);
                case DATETIME -> value instanceof String text && LocalDateTime.parse(text.replace(' ', 'T')) != null;
                case STRINGS, DECIMALS -> false;
            };
        } catch (DateTimeParseException invalid) {
            valid = false;
        }
        if (!valid) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, config.getDisplayName() + "的值不符合字段定义");
        }
    }
}
