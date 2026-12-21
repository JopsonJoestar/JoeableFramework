package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Collection;
import java.util.List;

public interface IPackService extends ICrudService<Pack> {

    boolean existsLocinOrStockReference(String packId);

    PageResult<Pack> listPage(PackPageQuery query);

    List<Pack> listByIdsForUpdate(Collection<String> packIds);

    boolean updateEnabledById(Pack entity, Boolean enabled);

    boolean deleteByIdAndVersion(Pack entity);

    PageResult<BaseOption> listOptions(BaseOptionQuery query);
}
