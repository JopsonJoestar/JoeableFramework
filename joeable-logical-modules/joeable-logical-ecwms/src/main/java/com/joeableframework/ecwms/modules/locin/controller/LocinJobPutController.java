package com.joeableframework.ecwms.modules.locin.controller;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.CancelPutawayParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.PutawayParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.PendingPutaway;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.PutRecord;
import com.joeableframework.ecwms.modules.locin.facade.ILocinJobPutFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/locin/job-put")
@RequiredArgsConstructor
public class LocinJobPutController {

    private final ILocinJobPutFacade locinJobPutFacade;

    @GetMapping("/pending-putaway")
    @HasPermission("Ecwms:Locin:JobPut:PendingPutaway")
    public R<List<PendingPutaway>> doPendingPutaway(@RequestParam("locinJobId") @NotBlank @Size(max = 32) String locinJobId,
            @RequestParam(value = "barcode", required = false) @Size(max = 100) String barcode) {
        return locinJobPutFacade.doPendingPutaway(locinJobId, barcode);
    }

    @GetMapping("/records")
    @HasPermission("Ecwms:Locin:JobPut:Records")
    public R<List<PutRecord>> doRecords(@RequestParam("locinJobId") @NotBlank @Size(max = 32) String locinJobId) {
        return locinJobPutFacade.doRecords(locinJobId);
    }

    @PostMapping("/putaway")
    @HasPermission("Ecwms:Locin:JobPut:Putaway")
    @SysLog(value = "确认上架", module = "上架作业")
    public R<String> doPutaway(@Valid @RequestBody PutawayParam param) {
        return locinJobPutFacade.doPutaway(param);
    }

    @PostMapping("/cancel-putaway")
    @HasPermission("Ecwms:Locin:JobPut:CancelPutaway")
    @SysLog(value = "撤销上架", module = "上架作业")
    public R<Void> doCancelPutaway(@Valid @RequestBody CancelPutawayParam param) {
        return locinJobPutFacade.doCancelPutaway(param);
    }
}
