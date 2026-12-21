package com.joeableframework.ecwms.modules.locner.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveAuditParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveCancelParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveCreateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveExecuteParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveInstantParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MovePageQuery;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveUpdateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.MoveDetail;

public interface ILocnerMoveFacade {

    R<PageResult<MoveDetail>> doPageGrid(MovePageQuery query);

    R<MoveDetail> doGetById(String warehouseId, String locnerMoveId);

    R<String> doCreate(MoveCreateParam param);

    R<String> doUpdateById(MoveUpdateParam param);

    R<String> doAuditById(MoveAuditParam param);

    R<String> doExecute(MoveExecuteParam param);

    R<String> doCancel(MoveCancelParam param);

    R<String> doInstant(MoveInstantParam param);
}
