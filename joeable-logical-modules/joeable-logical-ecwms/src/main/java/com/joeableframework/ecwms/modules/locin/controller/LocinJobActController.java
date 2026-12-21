package com.joeableframework.ecwms.modules.locin.controller;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.CancelReceiptParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.ForceCompleteParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.ReceiveParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.BinScan;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.ReceiptRecord;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.TaskScan;
import com.joeableframework.ecwms.modules.locin.facade.ILocinJobActFacade;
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
@RequestMapping("/locin/job-act")
@RequiredArgsConstructor
public class LocinJobActController {

    private final ILocinJobActFacade locinJobActFacade;

    @GetMapping("/scan-sku")
    @HasPermission("Ecwms:Locin:JobAct:ScanSku")
    public R<List<TaskScan>> doScanSku(@RequestParam(value = "locinJobId") @NotBlank @Size(max = 32) String locinJobId,
            @RequestParam(value = "barcode") @NotBlank @Size(max = 100) String barcode) {
        return locinJobActFacade.doScanSku(locinJobId, barcode);
    }

    @GetMapping("/scan-pallet")
    @HasPermission("Ecwms:Locin:JobAct:ScanPallet")
    public R<List<TaskScan>> doScanPallet(@RequestParam(value = "locinJobId") @NotBlank @Size(max = 32) String locinJobId,
            @RequestParam(value = "palletNo") @NotBlank @Size(max = 100) String palletNo) {
        return locinJobActFacade.doScanPallet(locinJobId, palletNo);
    }

    @GetMapping("/scan-bin")
    @HasPermission("Ecwms:Locin:JobAct:ScanBin")
    public R<BinScan> doScanBin(@RequestParam(value = "locinJobId") @NotBlank @Size(max = 32) String locinJobId,
            @RequestParam(value = "barcode") @NotBlank @Size(max = 100) String barcode) {
        return locinJobActFacade.doScanBin(locinJobId, barcode);
    }

    @GetMapping("/records")
    @HasPermission("Ecwms:Locin:JobAct:Records")
    public R<List<ReceiptRecord>> doRecords(@RequestParam(value = "locinJobId") @NotBlank @Size(max = 32) String locinJobId) {
        return locinJobActFacade.doRecords(locinJobId);
    }

    @PostMapping("/receive")
    @HasPermission("Ecwms:Locin:JobAct:Receive")
    @SysLog(value = "确认收货", module = "入库作业")
    public R<String> doReceive(@Valid @RequestBody ReceiveParam param) {
        return locinJobActFacade.doReceive(param);
    }

    @PostMapping("/force-complete")
    @HasPermission("Ecwms:Locin:JobAct:ForceComplete")
    @SysLog(value = "短收强制完成", module = "入库作业")
    public R<Void> doForceComplete(@Valid @RequestBody ForceCompleteParam param) {
        return locinJobActFacade.doForceComplete(param);
    }

    @PostMapping("/cancel-receipt")
    @HasPermission("Ecwms:Locin:JobAct:CancelReceipt")
    @SysLog(value = "撤销收货", module = "入库作业")
    public R<Void> doCancelReceipt(@Valid @RequestBody CancelReceiptParam param) {
        return locinJobActFacade.doCancelReceipt(param);
    }
}
