package com.joeableframework.ecwms.modules.locout.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LoadCancelParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LoadConfirmParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LoadRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.ReviewRow;

public interface ILocoutLoadFacade {

    PageResult<LoadRow> doPageGrid(ExecutionPageQuery param);

    PageResult<ReviewRow> doListCandidates(ExecutionPageQuery param);

    LoadRow doGetById(String warehouseId, String locoutLoadId);

    String doCreate(LoadConfirmParam param);

    String doUpdateById(LoadConfirmParam param);

    String doConfirm(LoadConfirmParam param);

    void doCancel(LoadCancelParam param);
}
