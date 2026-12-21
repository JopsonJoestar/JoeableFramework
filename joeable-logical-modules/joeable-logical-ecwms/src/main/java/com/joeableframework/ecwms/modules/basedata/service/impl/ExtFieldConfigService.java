package com.joeableframework.ecwms.modules.basedata.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.common.enums.ExtScopeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.entity.ExtFieldConfig;
import com.joeableframework.ecwms.modules.basedata.mapper.ExtFieldConfigMapper;
import com.joeableframework.ecwms.modules.basedata.service.IExtFieldConfigService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ExtFieldConfigService extends CrudService<ExtFieldConfigMapper, ExtFieldConfig> implements IExtFieldConfigService {

    @Override
    public boolean existsByEntrusterId(String entrusterId) {
        return exists(Wrappers.<ExtFieldConfig>lambdaQuery().eq(ExtFieldConfig::getEntrusterId, entrusterId));
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<ExtFieldConfig> listPage(ExtFieldConfigPageQuery query) {
        var page = getBaseMapper().selectConfigPage(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    public List<ExtFieldConfig> listEnabled(String entrusterId, ExtScopeEnum extScope) {
        return list(Wrappers.<ExtFieldConfig>lambdaQuery()
                .eq(ExtFieldConfig::getEntrusterId, entrusterId)
                .eq(ExtFieldConfig::getExtScope, extScope)
                .eq(ExtFieldConfig::getEnabled, true)
                .orderByAsc(ExtFieldConfig::getSortNo, ExtFieldConfig::getExtFieldConfigId));
    }

    @Override
    public boolean updateLockedById(ExtFieldConfig config) {
        return updateFieldsById(config, fields -> fields.set(ExtFieldConfig::getLocked, true));
    }

    @Override
    public boolean updateEnabledById(ExtFieldConfig entity, Boolean enabled) {
        return updateFieldsById(entity, fields -> fields.set(ExtFieldConfig::getEnabled, enabled));
    }

    @Override
    public boolean deleteByIdAndVersion(ExtFieldConfig entity) {
        return delete(Wrappers.<ExtFieldConfig>lambdaQuery().eq(ExtFieldConfig::getExtFieldConfigId, entity.getExtFieldConfigId())
                .eq(ExtFieldConfig::getVersion, entity.getVersion()));
    }
}
