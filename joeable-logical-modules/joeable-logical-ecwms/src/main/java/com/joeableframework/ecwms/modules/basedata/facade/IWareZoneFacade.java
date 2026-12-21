package com.joeableframework.ecwms.modules.basedata.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZoneCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZoneDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZoneEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZonePageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZoneUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.WareZoneRow;

public interface IWareZoneFacade {

    R<PageResult<WareZoneRow>> doPageGrid(WareZonePageQuery query);

    R<WareZoneRow> doGetById(String wareZoneId);

    R<String> doCreate(WareZoneCreateParam param);

    R<String> doUpdateById(WareZoneUpdateParam param);

    R<Boolean> doEnabledById(WareZoneEnabledParam param);

    R<Void> doDeleteById(WareZoneDeleteParam param);

    R<PageResult<BaseOption>> doOptions(BaseOptionQuery query);
}
