package com.joeableframework.ecwms.modules.pda.controller;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickConfirmParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickExceptionParam;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutPickFacade;
import com.joeableframework.ecwms.modules.pda.domain.dto.param.PdaPickQuery;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaOutbound;
import com.joeableframework.ecwms.modules.pda.facade.IPdaOutboundFacade;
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
@RequestMapping("/pda/pick")
@RequiredArgsConstructor
public class PdaPickController {

    private final IPdaOutboundFacade pdaOutboundFacade;
    private final ILocoutPickFacade locoutPickFacade;

    @GetMapping("/scan")
    @HasPermission("Ecwms:Pda:Pick:Scan")
    public R<PdaOutbound> doScanPick(@Valid @ModelAttribute PdaPickQuery query) {
        return pdaOutboundFacade.doScanPick(query);
    }

    @PostMapping("/confirm")
    @HasPermission("Ecwms:Pda:Pick:Confirm")
    @SysLog(value = "确认拣货", module = "手持出库")
    public R<Boolean> doConfirm(@Valid @RequestBody PickConfirmParam param) {
        locoutPickFacade.doConfirm(param);
        return R.ok(true);
    }

    @PostMapping("/exception")
    @HasPermission("Ecwms:Pda:Pick:Exception")
    @SysLog(value = "反馈拣货异常", module = "手持出库")
    public R<Boolean> doException(@Valid @RequestBody PickExceptionParam param) {
        locoutPickFacade.doException(param);
        return R.ok(true);
    }
}
