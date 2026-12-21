package com.joeableframework.ecwms.modules.basedata.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinBatchCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinBatchUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinCapacityQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.WareBinCapacityResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.WareBinRow;

public interface IWareBinFacade {

    R<PageResult<WareBinRow>> doPageGrid(WareBinPageQuery query);

    R<WareBinRow> doGetById(String wareBinId);

    R<String> doCreate(WareBinCreateParam param);

    R<String> doUpdateById(WareBinUpdateParam param);

    R<Boolean> doEnabledById(WareBinEnabledParam param);

    R<Void> doDeleteById(WareBinDeleteParam param);

    R<Integer> doBatchCreate(WareBinBatchCreateParam param);

    R<Integer> doBatchUpdate(WareBinBatchUpdateParam param);

    R<WareBinCapacityResult> doCapacity(WareBinCapacityQuery query);

    R<PageResult<BaseOption>> doOptions(BaseOptionQuery query);
}
