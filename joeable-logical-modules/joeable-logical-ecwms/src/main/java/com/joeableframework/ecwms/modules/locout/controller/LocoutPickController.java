package com.joeableframework.ecwms.modules.locout.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickConfirmParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickExceptionParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickRollbackParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.PickRow;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutPickFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/locout/job-pick")
@RequiredArgsConstructor
public class LocoutPickController {

    private final ILocoutPickFacade locoutPickFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Locout:JobPick:Page")
    public R<PageResult<PickRow>> doPageGrid(@Valid @ModelAttribute ExecutionPageQuery param) {
        return R.ok(locoutPickFacade.doPageGrid(param));
    }

    @PostMapping("/confirm")
    @HasPermission("Ecwms:Locout:JobPick:Confirm")
    @SysLog(value = "确认拣货", module = "出库管理")
    public R<Void> doConfirm(@Valid @RequestBody PickConfirmParam param) {
        locoutPickFacade.doConfirm(param);
        return R.ok();
    }

    @PostMapping("/exception")
    @HasPermission("Ecwms:Locout:JobPick:Exception")
    @SysLog(value = "反馈拣货异常", module = "出库管理")
    public R<Void> doException(@Valid @RequestBody PickExceptionParam param) {
        locoutPickFacade.doException(param);
        return R.ok();
    }

    @PostMapping("/rollback")
    @HasPermission("Ecwms:Locout:JobPick:Rollback")
    @SysLog(value = "撤销拣货", module = "出库管理")
    public R<Void> doRollback(@Valid @RequestBody PickRollbackParam param) {
        locoutPickFacade.doRollback(param);
        return R.ok();
    }
}
