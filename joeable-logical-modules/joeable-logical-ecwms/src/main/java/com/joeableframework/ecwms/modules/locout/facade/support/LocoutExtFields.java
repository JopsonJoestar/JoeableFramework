package com.joeableframework.ecwms.modules.locout.facade.support;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.ExtScopeEnum;
import com.joeableframework.ecwms.modules.basedata.convert.ExtFieldConfigConvert;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.ExtFieldConfigRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.ExtFieldConfig;
import com.joeableframework.ecwms.modules.basedata.extfield.ExtFieldRules;
import com.joeableframework.ecwms.modules.basedata.service.IExtFieldConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
public class LocoutExtFields {

    private final IExtFieldConfigService extFieldConfigService;
    private final ExtFieldConfigConvert extFieldConfigConvert;
    private final ExtFieldRules extFieldRules;

    public List<ExtFieldConfigRow> fields(String entrusterId) {
        return Stream.of(ExtScopeEnum.OUTBOUND, ExtScopeEnum.ITEM)
                .flatMap(scope -> extFieldConfigService.listEnabled(entrusterId, scope).stream())
                .filter(config -> config.getFormVisible() || config.getDetailVisible()).map(config -> {
                    var row = extFieldConfigConvert.toRow(config);
                    row.setOptions(extFieldRules.options(config));
                    row.setRemark(null);
                    row.setCreateId(null);
                    row.setUpdateId(null);
                    return row;
                }).toList();
    }

    List<ExtFieldConfig> items(String entrusterId) {
        return extFieldConfigService.listEnabled(entrusterId, ExtScopeEnum.ITEM);
    }

    Map<String, Object> read(String json, List<ExtFieldConfig> configs, boolean edit) {
        return extFieldRules.visible(json, configs, edit ? ExtFieldConfig::getFormVisible : ExtFieldConfig::getDetailVisible);
    }

    Map<String, Object> basic(String entrusterId, String json, boolean edit) {
        return read(json, extFieldConfigService.listEnabled(entrusterId, ExtScopeEnum.OUTBOUND), edit);
    }

    public void store(String entrusterId, String original, Map<String, Object> patch, Consumer<String> setter) {
        merge(original, patch, extFieldConfigService.listEnabled(entrusterId, ExtScopeEnum.OUTBOUND), setter);
    }

    void merge(String original, Map<String, Object> patch, List<ExtFieldConfig> configs, Consumer<String> setter) {
        setter.accept(original);
        for (var field : extFieldRules.merge(original, patch, configs, setter)) {
            if (!extFieldConfigService.updateLockedById(field)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
            field.setLocked(true);
        }
    }
}
