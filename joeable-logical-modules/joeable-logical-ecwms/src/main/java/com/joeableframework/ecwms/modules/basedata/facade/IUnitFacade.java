package com.joeableframework.ecwms.modules.basedata.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.StandardImportParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitConvertParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportPreview;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.UnitRow;

public interface IUnitFacade {

    R<PageResult<UnitRow>> doPageGrid(UnitPageQuery query);

    R<UnitRow> doGetById(String unitId);

    R<String> doCreate(UnitCreateParam param);

    R<String> doUpdateById(UnitUpdateParam param);

    R<Boolean> doEnabledById(UnitEnabledParam param);

    R<String> doConvert(UnitConvertParam param);

    R<PageResult<BaseOption>> doOptions(BaseOptionQuery query);

    R<StandardImportPreview> doImportPreview();

    R<StandardImportResult> doImport(StandardImportParam param);
}
