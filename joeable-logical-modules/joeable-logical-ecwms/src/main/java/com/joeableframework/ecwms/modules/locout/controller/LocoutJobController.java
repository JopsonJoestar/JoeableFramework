package com.joeableframework.ecwms.modules.locout.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutAttachmentSaveParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobActionParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobAuditParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobBatchParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobCreateParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobUpdateParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderBatchParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutJobDetail;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutJobFacade;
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
@RequestMapping("/locout/job")
@RequiredArgsConstructor
public class LocoutJobController {

    private final ILocoutJobFacade locoutJobFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Locout:Job:Page")
    public R<PageResult<LocoutJobDetail>> doPageGrid(@Valid @ModelAttribute LocoutJobPageQuery query) {
        return locoutJobFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:Locout:Job:GetById")
    public R<LocoutJobDetail> doGetById(
            @RequestParam("locoutJobId") @NotBlank @Size(max = 32) String locoutJobId,
            @RequestParam(value = "edit", defaultValue = "false") boolean edit) {
        return locoutJobFacade.doGetById(locoutJobId, edit);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:Locout:Job:Create")
    @SysLog(value = "新增出库作业", module = "出库作业")
    public R<String> doCreate(@Valid @RequestBody LocoutJobCreateParam param) {
        return locoutJobFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:Locout:Job:UpdateById")
    @SysLog(value = "修改出库作业", module = "出库作业")
    public R<String> doUpdateById(@Valid @RequestBody LocoutJobUpdateParam param) {
        return locoutJobFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.AUDIT)
    @HasPermission("Ecwms:Locout:Job:Audit")
    @SysLog(value = "审核或撤审出库作业", module = "出库作业")
    public R<Void> doAuditById(@Valid @RequestBody LocoutJobAuditParam param) {
        return locoutJobFacade.doAuditById(param);
    }

    @PostMapping("/void")
    @HasPermission("Ecwms:Locout:Job:Void")
    @SysLog(value = "作废出库作业", module = "出库作业")
    public R<Void> doVoid(@Valid @RequestBody LocoutJobActionParam param) {
        return locoutJobFacade.doVoid(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Ecwms:Locout:Job:DeleteById")
    @SysLog(value = "删除出库作业", module = "出库作业")
    public R<Void> doDeleteById(@Valid @RequestBody LocoutJobActionParam param) {
        return locoutJobFacade.doDeleteById(param);
    }

    @PostMapping("/attachments")
    @HasPermission("Ecwms:Locout:Job:Attachments")
    @SysLog(value = "维护附件出库作业", module = "出库作业")
    public R<Void> doAttachments(@Valid @RequestBody LocoutAttachmentSaveParam param) {
        return locoutJobFacade.doAttachments(param);
    }

    @GetMapping("/attachment")
    @HasPermission("Ecwms:Locout:Job:Attachment")
    public void doAttachment(
            @RequestParam("locoutJobId") @NotBlank @Size(max = 32) String locoutJobId,
            @RequestParam("locoutJobAttachmentId") @NotBlank @Size(max = 32) String locoutJobAttachmentId,
            HttpServletResponse response) throws IOException {
        locoutJobFacade.doAttachment(locoutJobId, locoutJobAttachmentId, response);
    }

    @PostMapping("/batch-audit")
    @HasPermission("Ecwms:Locout:Job:BatchAudit")
    @SysLog(value = "批量审核出库作业", module = "出库作业")
    public R<Void> doBatchAudit(@Valid @RequestBody LocoutJobBatchParam param) {
        return locoutJobFacade.doBatchAudit(param);
    }

    @PostMapping("/create-from-order")
    @HasPermission("Ecwms:Locout:Job:CreateFromOrder")
    @SysLog(value = "按订单明细下达作业", module = "出库作业")
    public R<String> doCreateFromOrder(@Valid @RequestBody LocoutJobCreateParam param) {
        return locoutJobFacade.doCreateFromOrder(param);
    }

    @PostMapping("/batch-create")
    @HasPermission("Ecwms:Locout:Job:BatchCreate")
    @SysLog(value = "按订单批量下达作业", module = "出库作业")
    public R<Void> doBatchCreate(@Valid @RequestBody LocoutOrderBatchParam param) {
        return locoutJobFacade.doBatchCreate(param);
    }
}
