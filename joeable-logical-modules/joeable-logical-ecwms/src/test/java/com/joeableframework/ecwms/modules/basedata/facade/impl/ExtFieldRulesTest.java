package com.joeableframework.ecwms.modules.basedata.facade.impl;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.DataTypeEnum;
import com.joeableframework.ecwms.common.enums.ExtControlEnum;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.ExtFieldConfig;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExtFieldRulesTest {

    private final ExtFieldRules rules = new ExtFieldRules(JsonMapper.builder().build());

    @Test
    void acceptsOnlyCompatibleScalarControlsAndUniqueChoices() {
        var config = field(DataTypeEnum.STRING, ExtControlEnum.SELECT);
        var red = option("01");
        assertThatThrownBy(() -> rules.checkDefinition(config, List.of(red, red))).isInstanceOf(BusinessException.class);
        rules.checkDefinition(config, List.of(red));
        config.setLocked(true);
        assertThatThrownBy(() -> rules.checkDefinition(config, List.of(option("02"))))
                .isInstanceOf(BusinessException.class).hasMessageContaining("选项编码");
        rules.checkDefinition(config, List.of(red, option("02")));
        assertThat(rules.options(config)).extracting(ExtFieldOption::getCode).containsExactly("01", "02");
        config.setDataType(DataTypeEnum.STRINGS);
        assertThatThrownBy(() -> rules.checkDefinition(config, List.of(red))).isInstanceOf(BusinessException.class);
        config.setDataType(DataTypeEnum.STRING);
        config.setFormVisible(false);
        assertThatThrownBy(() -> rules.checkDefinition(config, List.of(red))).hasMessageContaining("表单");
    }

    @Test
    void updatesOnlySubmittedEditableValuesAndPreservesFalseZeroAndHiddenHistory() {
        var sku = new Sku();
        sku.setSkuExtJson("{\"notes\":\"keep\",\"old\":0,\"key\":true}");
        var config = field(DataTypeEnum.BOOLEAN, ExtControlEnum.SWITCH);
        assertThat(rules.merge(sku, Map.of("key", false), List.of(config))).containsExactly(config);
        assertThat(sku.getSkuExtJson()).contains("\"key\":false", "\"notes\":\"keep\"", "\"old\":0");
        assertThat(rules.visible(sku.getSkuExtJson(), List.of(config), ExtFieldConfig::getListVisible))
                .containsOnlyKeys("key");
        config.setDetailVisible(false);
        assertThat(rules.visible(sku.getSkuExtJson(), List.of(config), ExtFieldConfig::getDetailVisible)).isEmpty();
        assertThatThrownBy(() -> rules.merge(sku, Map.of("notes", "changed"), List.of(config)))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> rules.merge(sku, Map.of("key", "false"), List.of(config)))
                .isInstanceOf(BusinessException.class);
        config.setLocked(true);
        assertThat(rules.merge(sku, Map.of(), List.of(config))).isEmpty();
        assertThatThrownBy(() -> rules.merge(new Sku(), Map.of(), List.of(config)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void acceptsOnlyConfiguredSearchKeysAndValidTypedValues() {
        var date = field(DataTypeEnum.DATE, ExtControlEnum.DATE);
        assertThat(rules.filters("{\"key\":\"2028-02-29\"}", List.of(date))).containsEntry("key", "2028-02-29");
        for (String invalid : List.of("{\"key\":\"2026-02-29\"}", "{\"$.key\":0}", "{\"key\":[]}", "null", "[]")) {
            assertThatThrownBy(() -> rules.filters(invalid, List.of(date))).isInstanceOf(BusinessException.class);
        }
        date.setQueryVisible(false);
        assertThatThrownBy(() -> rules.filters("{\"key\":\"2028-02-29\"}", List.of(date)))
                .isInstanceOf(BusinessException.class);
        var choice = field(DataTypeEnum.STRING, ExtControlEnum.RADIO);
        rules.checkDefinition(choice, List.of(option("001")));
        assertThatThrownBy(() -> rules.filters("{\"key\":\"1\"}", List.of(choice))).isInstanceOf(BusinessException.class);
        assertThat(rules.filters("{\"key\":\"001\"}", List.of(choice))).containsEntry("key", "001");
    }

    private ExtFieldOption option(String code) {
        var option = new ExtFieldOption();
        option.setCode(code);
        option.setLabel("选项" + code);
        return option;
    }

    private ExtFieldConfig field(DataTypeEnum type, ExtControlEnum control) {
        var field = new ExtFieldConfig();
        field.setFieldName("key");
        field.setDisplayName("测试字段");
        field.setControlType(control);
        field.setDataType(type);
        field.setRequired(true);
        field.setFormVisible(true);
        field.setQueryVisible(true);
        field.setListVisible(true);
        return field;
    }
}
