package com.joeableframework.ecwms.modules.locner.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveAuditParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveCancelParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveCreateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveExecuteParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MovePageQuery;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.MoveUpdateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.MoveDetail;
import com.joeableframework.ecwms.modules.locner.facade.ILocnerMoveFacade;
import com.joeableframework.security.annotation.HasPermission;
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

@RestController
@RequestMapping("/locner/move")
@RequiredArgsConstructor
public class LocnerMoveController {

    private final ILocnerMoveFacade locnerMoveFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Locner:Move:Page")
    public R<PageResult<MoveDetail>> doPageGrid(@Valid @ModelAttribute MovePageQuery query) {
        return locnerMoveFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:Locner:Move:GetById")
    public R<MoveDetail> doGetById(
            @RequestParam("warehouseId") @NotBlank @Size(max = 32) String warehouseId,
            @RequestParam("locnerMoveId") @NotBlank @Size(max = 32) String locnerMoveId) {
        return locnerMoveFacade.doGetById(warehouseId, locnerMoveId);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:Locner:Move:Create")
    @SysLog(value = "暂存移仓计划", module = "库存移仓")
    public R<String> doCreate(@Valid @RequestBody MoveCreateParam param) {
        return locnerMoveFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:Locner:Move:UpdateById")
    @SysLog(value = "修改移仓计划", module = "库存移仓")
    public R<String> doUpdateById(@Valid @RequestBody MoveUpdateParam param) {
        return locnerMoveFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.AUDIT)
    @HasPermission("Ecwms:Locner:Move:Audit")
    @SysLog(value = "审核移仓计划", module = "库存移仓")
    public R<String> doAuditById(@Valid @RequestBody MoveAuditParam param) {
        return locnerMoveFacade.doAuditById(param);
    }

    @PostMapping("/execute")
    @HasPermission("Ecwms:Locner:Move:Execute")
    @SysLog(value = "执行移仓", module = "库存移仓")
    public R<String> doExecute(@Valid @RequestBody MoveExecuteParam param) {
        return locnerMoveFacade.doExecute(param);
    }

    @PostMapping("/cancel")
    @HasPermission("Ecwms:Locner:Move:Cancel")
    @SysLog(value = "取消移仓计划", module = "库存移仓")
    public R<String> doCancel(@Valid @RequestBody MoveCancelParam param) {
        return locnerMoveFacade.doCancel(param);
    }
}
