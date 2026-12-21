package com.joeableframework.ecwms.modules.locin.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinAttachmentSaveParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobActionParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobAuditParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobCreateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobPageQuery;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobUpdateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinJobDetail;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public interface ILocinJobFacade {

    R<PageResult<LocinJobDetail>> doPageGrid(LocinJobPageQuery query);

    R<LocinJobDetail> doGetById(String locinJobId, boolean edit);

    R<String> doCreate(LocinJobCreateParam param);

    R<String> doUpdateById(LocinJobUpdateParam param);

    R<Void> doAuditById(LocinJobAuditParam param);

    R<Void> doVoid(LocinJobActionParam param);

    R<Void> doDeleteById(LocinJobActionParam param);

    R<Void> doAttachments(LocinAttachmentSaveParam param);

    void doAttachment(String locinJobId, String locinJobAttachmentId, HttpServletResponse response) throws IOException;
}
