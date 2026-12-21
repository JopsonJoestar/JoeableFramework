package com.joeableframework.ecwms.modules.locout.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LoadCancelParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LoadConfirmParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LoadRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.ReviewRow;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutLoadFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/locout/load")
@RequiredArgsConstructor
public class LocoutLoadController {

    private final ILocoutLoadFacade locoutLoadFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Locout:Load:Page")
    public R<PageResult<LoadRow>> doPageGrid(@Valid @ModelAttribute ExecutionPageQuery param) {
        return R.ok(locoutLoadFacade.doPageGrid(param));
    }

    @GetMapping("/candidates")
    @HasPermission("Ecwms:Locout:Load:Candidates")
    public R<PageResult<ReviewRow>> doListCandidates(@Valid @ModelAttribute ExecutionPageQuery param) {
        return R.ok(locoutLoadFacade.doListCandidates(param));
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:Locout:Load:GetById")
    public R<LoadRow> doGetById(
            @RequestParam("warehouseId") @NotBlank @Size(max = 32) String warehouseId,
            @RequestParam("locoutLoadId") @NotBlank @Size(max = 32) String locoutLoadId) {
        return R.ok(locoutLoadFacade.doGetById(warehouseId, locoutLoadId));
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:Locout:Load:Create")
    @SysLog(value = "暂存装车", module = "出库管理")
    public R<String> doCreate(@Valid @RequestBody LoadConfirmParam param) {
        return R.ok(locoutLoadFacade.doCreate(param));
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:Locout:Load:UpdateById")
    @SysLog(value = "修改装车", module = "出库管理")
    public R<String> doUpdateById(@Valid @RequestBody LoadConfirmParam param) {
        return R.ok(locoutLoadFacade.doUpdateById(param));
    }

    @PostMapping("/confirm")
    @HasPermission("Ecwms:Locout:Load:Confirm")
    @SysLog(value = "确认装车", module = "出库管理")
    public R<String> doConfirm(@Valid @RequestBody LoadConfirmParam param) {
        return R.ok(locoutLoadFacade.doConfirm(param));
    }

    @PostMapping("/cancel")
    @HasPermission("Ecwms:Locout:Load:Cancel")
    @SysLog(value = "作废装车", module = "出库管理")
    public R<Void> doCancel(@Valid @RequestBody LoadCancelParam param) {
        locoutLoadFacade.doCancel(param);
        return R.ok();
    }
}
