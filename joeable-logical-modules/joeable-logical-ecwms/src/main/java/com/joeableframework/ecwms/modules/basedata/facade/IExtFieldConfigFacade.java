package com.joeableframework.ecwms.modules.basedata.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.common.enums.ExtScopeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.ExtFieldConfigRow;

import java.util.List;

public interface IExtFieldConfigFacade {

    R<PageResult<ExtFieldConfigRow>> doPageGrid(ExtFieldConfigPageQuery query);

    R<ExtFieldConfigRow> doGetById(String extFieldConfigId);

    R<String> doCreate(ExtFieldConfigCreateParam param);

    R<String> doUpdateById(ExtFieldConfigUpdateParam param);

    R<Boolean> doEnabledById(ExtFieldConfigEnabledParam param);

    R<Void> doDeleteById(ExtFieldConfigDeleteParam param);

    R<List<ExtFieldConfigRow>> doList(String entrusterId, ExtScopeEnum extScope);
}
