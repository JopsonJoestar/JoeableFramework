package com.joeableframework.ecwms.modules.locout.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickConfirmParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickExceptionParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickRollbackParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.PickRow;

public interface ILocoutPickFacade {

    PageResult<PickRow> doPageGrid(ExecutionPageQuery param);

    void doConfirm(PickConfirmParam param);

    void doException(PickExceptionParam param);

    void doRollback(PickRollbackParam param);
}
