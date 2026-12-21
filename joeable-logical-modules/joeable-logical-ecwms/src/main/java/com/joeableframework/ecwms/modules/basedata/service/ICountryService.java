package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CountryPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Country;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface ICountryService extends ICrudService<Country> {

    List<Country> listForImport(boolean lock);

    PageResult<Country> listPage(CountryPageQuery query);

    boolean updateEnabledById(Country country, Boolean enabled);

    PageResult<BaseOption> listOptions(BaseOptionQuery query);
}
