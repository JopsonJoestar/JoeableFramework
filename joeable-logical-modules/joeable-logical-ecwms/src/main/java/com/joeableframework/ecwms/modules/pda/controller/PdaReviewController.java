package com.joeableframework.ecwms.modules.pda.controller;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ReviewConfirmParam;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutReviewFacade;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaOutbound;
import com.joeableframework.ecwms.modules.pda.facade.IPdaOutboundFacade;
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

@RestController
@RequestMapping("/pda/review")
@RequiredArgsConstructor
public class PdaReviewController {

    private final IPdaOutboundFacade pdaOutboundFacade;
    private final ILocoutReviewFacade locoutReviewFacade;

    @GetMapping("/scan")
    @HasPermission("Ecwms:Pda:Review:Scan")
    public R<PdaOutbound> doScanReview(
            @RequestParam("warehouseId") @NotBlank @Size(max = 32) String warehouseId,
            @RequestParam("number") @NotBlank @Size(max = 80) String number) {
        return pdaOutboundFacade.doScanReview(warehouseId, number);
    }

    @PostMapping("/confirm")
    @HasPermission("Ecwms:Pda:Review:Confirm")
    @SysLog(value = "确认打包复核", module = "手持出库")
    public R<Boolean> doConfirm(@Valid @RequestBody ReviewConfirmParam param) {
        locoutReviewFacade.doConfirm(param);
        return R.ok(true);
    }
}
