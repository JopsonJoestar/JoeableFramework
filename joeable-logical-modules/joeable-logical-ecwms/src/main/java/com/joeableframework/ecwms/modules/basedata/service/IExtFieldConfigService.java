package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.common.enums.ExtScopeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.entity.ExtFieldConfig;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface IExtFieldConfigService extends ICrudService<ExtFieldConfig> {

    boolean existsByEntrusterId(String entrusterId);

    PageResult<ExtFieldConfig> listPage(ExtFieldConfigPageQuery query);

    List<ExtFieldConfig> listEnabled(String entrusterId, ExtScopeEnum extScope);

    boolean updateLockedById(ExtFieldConfig config);

    boolean updateEnabledById(ExtFieldConfig entity, Boolean enabled);

    boolean deleteByIdAndVersion(ExtFieldConfig entity);
}
