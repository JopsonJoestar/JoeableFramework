package com.joeableframework.ecwms.modules.locin.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinAttachmentSaveParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobActionParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobAuditParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobCreateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobPageQuery;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobUpdateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinJobDetail;
import com.joeableframework.ecwms.modules.locin.facade.ILocinJobFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping("/locin/job")
@RequiredArgsConstructor
public class LocinJobController {

    private final ILocinJobFacade locinJobFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Locin:Job:Page")
    public R<PageResult<LocinJobDetail>> doPageGrid(@Valid @ModelAttribute LocinJobPageQuery query) {
        return locinJobFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:Locin:Job:GetById")
    public R<LocinJobDetail> doGetById(
            @RequestParam("locinJobId") @NotBlank @Size(max = 32) String locinJobId,
            @RequestParam(value = "edit", defaultValue = "false") boolean edit) {
        return locinJobFacade.doGetById(locinJobId, edit);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:Locin:Job:Create")
    @SysLog(value = "新增入库作业", module = "入库作业")
    public R<String> doCreate(@Valid @RequestBody LocinJobCreateParam param) {
        return locinJobFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:Locin:Job:UpdateById")
    @SysLog(value = "修改入库作业", module = "入库作业")
    public R<String> doUpdateById(@Valid @RequestBody LocinJobUpdateParam param) {
        return locinJobFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.AUDIT)
    @HasPermission("Ecwms:Locin:Job:Audit")
    @SysLog(value = "审核或撤审入库作业", module = "入库作业")
    public R<Void> doAuditById(@Valid @RequestBody LocinJobAuditParam param) {
        return locinJobFacade.doAuditById(param);
    }

    @PostMapping("/void")
    @HasPermission("Ecwms:Locin:Job:Void")
    @SysLog(value = "作废入库作业", module = "入库作业")
    public R<Void> doVoid(@Valid @RequestBody LocinJobActionParam param) {
        return locinJobFacade.doVoid(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Ecwms:Locin:Job:DeleteById")
    @SysLog(value = "删除入库作业", module = "入库作业")
    public R<Void> doDeleteById(@Valid @RequestBody LocinJobActionParam param) {
        return locinJobFacade.doDeleteById(param);
    }

    @PostMapping("/attachments")
    @HasPermission("Ecwms:Locin:Job:Attachments")
    @SysLog(value = "维护附件入库作业", module = "入库作业")
    public R<Void> doAttachments(@Valid @RequestBody LocinAttachmentSaveParam param) {
        return locinJobFacade.doAttachments(param);
    }

    @GetMapping("/attachment")
    @HasPermission("Ecwms:Locin:Job:Attachment")
    public void doAttachment(
            @RequestParam("locinJobId") @NotBlank @Size(max = 32) String locinJobId,
            @RequestParam("locinJobAttachmentId") @NotBlank @Size(max = 32) String locinJobAttachmentId,
            HttpServletResponse response) throws IOException {
        locinJobFacade.doAttachment(locinJobId, locinJobAttachmentId, response);
    }
}
