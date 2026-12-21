package com.joeableframework.ecwms.modules.locout.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutAttachmentSaveParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobActionParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobAuditParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobBatchParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobCreateParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobUpdateParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderBatchParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutJobDetail;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public interface ILocoutJobFacade {

    R<PageResult<LocoutJobDetail>> doPageGrid(LocoutJobPageQuery query);

    R<LocoutJobDetail> doGetById(String locoutJobId, boolean edit);

    R<String> doCreate(LocoutJobCreateParam param);

    R<String> doUpdateById(LocoutJobUpdateParam param);

    R<Void> doAuditById(LocoutJobAuditParam param);

    R<Void> doVoid(LocoutJobActionParam param);

    R<Void> doDeleteById(LocoutJobActionParam param);

    R<Void> doAttachments(LocoutAttachmentSaveParam param);

    void doAttachment(String locoutJobId, String locoutJobAttachmentId, HttpServletResponse response) throws IOException;

    R<Void> doBatchAudit(LocoutJobBatchParam param);

    R<String> doCreateFromOrder(LocoutJobCreateParam param);

    R<Void> doBatchCreate(LocoutOrderBatchParam param);
}
