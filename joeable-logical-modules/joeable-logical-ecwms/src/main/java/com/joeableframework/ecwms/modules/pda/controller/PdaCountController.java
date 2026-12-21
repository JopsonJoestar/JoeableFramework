package com.joeableframework.ecwms.modules.pda.controller;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountActionParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountRecordParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.CountOption;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.LocnerCountDetail;
import com.joeableframework.ecwms.modules.locner.facade.ILocnerCountFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/pda/count")
@RequiredArgsConstructor
public class PdaCountController {

    private final ILocnerCountFacade locnerCountFacade;

    @PostMapping("/claim")
    @HasPermission("Ecwms:Pda:Count:Claim")
    @SysLog(value = "领取盘点任务", module = "库存盘点")
    public R<LocnerCountDetail> doClaim(@Valid @RequestBody CountActionParam param) {
        return locnerCountFacade.doClaim(param);
    }

    @PostMapping("/record")
    @HasPermission("Ecwms:Pda:Count:Record")
    @SysLog(value = "录入盘点结果", module = "库存盘点")
    public R<LocnerCountDetail> doRecord(@Valid @RequestBody CountRecordParam param) {
        return locnerCountFacade.doRecord(param);
    }

    @GetMapping("/tasks")
    @HasPermission("Ecwms:Pda:Count:Tasks")
    public R<List<LocnerCountDetail>> doTasks(@RequestParam("warehouseId") @NotBlank @Size(max = 32) String warehouseId) {
        return locnerCountFacade.doTasks(warehouseId);
    }

    @GetMapping("/detail")
    @HasPermission("Ecwms:Pda:Count:Detail")
    public R<LocnerCountDetail> doDetail(
            @RequestParam("locnerCountId") @NotBlank @Size(max = 32) String locnerCountId,
            @RequestParam(value = "barcode", required = false) @Size(max = 100) String barcode) {
        return locnerCountFacade.doDetail(locnerCountId, barcode);
    }

    @GetMapping("/options")
    @HasPermission("Ecwms:Pda:Count:Options")
    public R<List<CountOption>> doOptions(
            @RequestParam("locnerCountId") @NotBlank @Size(max = 32) String locnerCountId,
            @RequestParam(value = "barcode", required = false) @Size(max = 100) String barcode) {
        return locnerCountFacade.doOptions(locnerCountId, barcode);
    }
}
