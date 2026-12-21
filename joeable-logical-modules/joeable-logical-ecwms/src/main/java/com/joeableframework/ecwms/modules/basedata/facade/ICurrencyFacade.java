package com.joeableframework.ecwms.modules.basedata.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CurrencyCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CurrencyEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CurrencyPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CurrencyUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.StandardImportParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.CurrencyRow;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportPreview;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportResult;

public interface ICurrencyFacade {

    R<PageResult<CurrencyRow>> doPageGrid(CurrencyPageQuery query);

    R<CurrencyRow> doGetById(String currencyId);

    R<String> doCreate(CurrencyCreateParam param);

    R<String> doUpdateById(CurrencyUpdateParam param);

    R<Boolean> doEnabledById(CurrencyEnabledParam param);

    R<PageResult<BaseOption>> doOptions(BaseOptionQuery query);

    R<StandardImportPreview> doImportPreview();

    R<StandardImportResult> doImport(StandardImportParam param);
}
