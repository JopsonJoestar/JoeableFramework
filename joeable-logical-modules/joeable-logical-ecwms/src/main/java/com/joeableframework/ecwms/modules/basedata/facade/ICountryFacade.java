package com.joeableframework.ecwms.modules.basedata.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CountryCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CountryEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CountryPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CountryUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.StandardImportParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.CountryRow;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportPreview;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportResult;

public interface ICountryFacade {

    R<PageResult<CountryRow>> doPageGrid(CountryPageQuery query);

    R<CountryRow> doGetById(String countryId);

    R<String> doCreate(CountryCreateParam param);

    R<String> doUpdateById(CountryUpdateParam param);

    R<Boolean> doEnabledById(CountryEnabledParam param);

    R<PageResult<BaseOption>> doOptions(BaseOptionQuery query);

    R<StandardImportPreview> doImportPreview();

    R<StandardImportResult> doImport(StandardImportParam param);
}
