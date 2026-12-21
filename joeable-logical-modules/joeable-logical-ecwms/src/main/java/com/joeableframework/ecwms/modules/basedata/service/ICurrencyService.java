package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CurrencyPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Currency;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface ICurrencyService extends ICrudService<Currency> {

    List<Currency> listForImport(boolean lock);

    PageResult<Currency> listPage(CurrencyPageQuery query);

    boolean updateEnabledById(Currency currency, Boolean enabled);

    PageResult<BaseOption> listOptions(BaseOptionQuery query);
}
