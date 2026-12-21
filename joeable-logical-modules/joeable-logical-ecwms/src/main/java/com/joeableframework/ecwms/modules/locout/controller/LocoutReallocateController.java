package com.joeableframework.ecwms.modules.locout.controller;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickReallocateParam;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutTaskFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/locout/job-pick")
@RequiredArgsConstructor
public class LocoutReallocateController {

    private final ILocoutTaskFacade taskFacade;

    @PostMapping("/reallocate")
    @HasPermission("Ecwms:Locout:JobPick:Reallocate")
    @SysLog(value = "更换拣货库存来源", module = "出库作业")
    public R<Void> doReallocate(@Valid @RequestBody PickReallocateParam param) {
        taskFacade.doReallocate(param);
        return R.ok();
    }
}
