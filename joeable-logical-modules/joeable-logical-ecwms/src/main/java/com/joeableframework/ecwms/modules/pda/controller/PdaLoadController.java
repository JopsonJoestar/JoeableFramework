package com.joeableframework.ecwms.modules.pda.controller;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LoadConfirmParam;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutLoadFacade;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaOutbound;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaVehicle;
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
@RequestMapping("/pda/load")
@RequiredArgsConstructor
public class PdaLoadController {

    private final IPdaOutboundFacade pdaOutboundFacade;
    private final ILocoutLoadFacade locoutLoadFacade;

    @GetMapping("/scan")
    @HasPermission("Ecwms:Pda:Load:Scan")
    public R<PdaOutbound> doScanLoad(
            @RequestParam("warehouseId") @NotBlank @Size(max = 32) String warehouseId,
            @RequestParam("number") @NotBlank @Size(max = 80) String number) {
        return pdaOutboundFacade.doScanLoad(warehouseId, number);
    }

    @PostMapping("/confirm")
    @HasPermission("Ecwms:Pda:Load:Confirm")
    @SysLog(value = "确认装车", module = "手持出库")
    public R<String> doConfirm(@Valid @RequestBody LoadConfirmParam param) {
        return R.ok(locoutLoadFacade.doConfirm(param));
    }

    @GetMapping("/vehicle")
    @HasPermission("Ecwms:Pda:Load:Vehicle")
    public R<PdaVehicle> doVehicle(@RequestParam("vehicleNo") @NotBlank @Size(max = 50) String vehicleNo) {
        return pdaOutboundFacade.doVehicle(vehicleNo);
    }
}
