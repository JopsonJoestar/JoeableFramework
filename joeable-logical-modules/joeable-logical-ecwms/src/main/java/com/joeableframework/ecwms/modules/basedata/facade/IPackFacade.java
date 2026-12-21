package com.joeableframework.ecwms.modules.basedata.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackConvertParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.PackRow;

import java.math.BigDecimal;

public interface IPackFacade {

    R<PageResult<PackRow>> doPageGrid(PackPageQuery query);

    R<PackRow> doGetById(String packId);

    R<String> doCreate(PackCreateParam param);

    R<String> doUpdateById(PackUpdateParam param);

    R<Boolean> doEnabledById(PackEnabledParam param);

    R<Void> doDeleteById(PackDeleteParam param);

    R<BigDecimal> doConvert(PackConvertParam param);

    R<PageResult<BaseOption>> doOptions(BaseOptionQuery query);
}
