package com.joeableframework.ecwms.modules.locner.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.FrozenCreateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.FrozenPageQuery;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.FrozenReleaseParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.FrozenDetail;

public interface ILocnerFrozenFacade {

    R<PageResult<FrozenDetail>> doPageGrid(FrozenPageQuery query);

    R<FrozenDetail> doGetById(String warehouseId, String locnerFrozenId);

    R<String> doFreeze(FrozenCreateParam param);

    R<String> doUnfreeze(FrozenReleaseParam param);
}
