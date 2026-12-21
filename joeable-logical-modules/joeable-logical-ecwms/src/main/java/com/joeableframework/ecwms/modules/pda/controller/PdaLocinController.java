package com.joeableframework.ecwms.modules.pda.controller;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.ForceCompleteParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.PutawayParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.ReceiveParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.BinScan;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.PendingPutaway;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.TaskScan;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinWorkPageQuery;
import com.joeableframework.ecwms.modules.pda.domain.dto.param.PdaPendingQuery;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaJob;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaWarehouse;
import com.joeableframework.ecwms.modules.pda.facade.IPdaLocinFacade;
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

import java.util.List;

@RestController
@RequestMapping("/pda/locin")
@RequiredArgsConstructor
public class PdaLocinController {

    private final IPdaLocinFacade pdaLocinFacade;

    @GetMapping("/warehouses")
    @HasPermission("Ecwms:Pda:Locin:Warehouses")
    public R<List<PdaWarehouse>> doWarehouses() {
        return pdaLocinFacade.doWarehouses();
    }

    @GetMapping("/jobs")
    @HasPermission("Ecwms:Pda:Locin:Jobs")
    public R<PageResult<PdaJob>> doJobs(@Valid @ModelAttribute LocinWorkPageQuery query) {
        return pdaLocinFacade.doJobs(query);
    }

    @GetMapping("/scan-job")
    @HasPermission("Ecwms:Pda:Locin:ScanJob")
    public R<PdaJob> doScanJob(@RequestParam(value = "warehouseId") @NotBlank @Size(max = 32) String warehouseId,
            @RequestParam(value = "locinJobNo") @NotBlank @Size(max = 100) String locinJobNo) {
        return pdaLocinFacade.doScanJob(warehouseId, locinJobNo);
    }

    @GetMapping("/scan-sku")
    @HasPermission("Ecwms:Pda:Locin:ScanSku")
    public R<List<TaskScan>> doScanSku(@RequestParam(value = "locinJobId") @NotBlank @Size(max = 32) String locinJobId,
            @RequestParam(value = "barcode") @NotBlank @Size(max = 100) String barcode) {
        return pdaLocinFacade.doScanSku(locinJobId, barcode);
    }

    @GetMapping("/scan-pallet")
    @HasPermission("Ecwms:Pda:Locin:ScanPallet")
    public R<List<TaskScan>> doScanPallet(@RequestParam(value = "locinJobId") @NotBlank @Size(max = 32) String locinJobId,
            @RequestParam(value = "palletNo") @NotBlank @Size(max = 100) String palletNo) {
        return pdaLocinFacade.doScanPallet(locinJobId, palletNo);
    }

    @GetMapping("/scan-bin")
    @HasPermission("Ecwms:Pda:Locin:ScanBin")
    public R<BinScan> doScanBin(@RequestParam(value = "warehouseId") @NotBlank @Size(max = 32) String warehouseId,
            @RequestParam(value = "barcode") @NotBlank @Size(max = 100) String barcode) {
        return pdaLocinFacade.doScanBin(warehouseId, barcode);
    }

    @PostMapping("/receive")
    @HasPermission("Ecwms:Pda:Locin:Receive")
    @SysLog(value = "确认收货", module = "手持入库作业")
    public R<String> doReceive(@Valid @RequestBody ReceiveParam param) {
        return pdaLocinFacade.doReceive(param);
    }

    @PostMapping("/force-complete")
    @HasPermission("Ecwms:Pda:Locin:ForceComplete")
    @SysLog(value = "短收强制完成", module = "手持入库作业")
    public R<Void> doForceComplete(@Valid @RequestBody ForceCompleteParam param) {
        return pdaLocinFacade.doForceComplete(param);
    }

    @GetMapping("/pending-putaway")
    @HasPermission("Ecwms:Pda:Locin:PendingPutaway")
    public R<List<PendingPutaway>> doPendingPutaway(@Valid @ModelAttribute PdaPendingQuery query) {
        return pdaLocinFacade.doPendingPutaway(query.getLocinJobId(), query.getBarcode(), query.getPalletNo());
    }

    @PostMapping("/putaway")
    @HasPermission("Ecwms:Pda:Locin:Putaway")
    @SysLog(value = "确认上架", module = "手持入库作业")
    public R<String> doPutaway(@Valid @RequestBody PutawayParam param) {
        return pdaLocinFacade.doPutaway(param);
    }

    @GetMapping("/records")
    @HasPermission("Ecwms:Pda:Locin:Records")
    public R<List<?>> doRecords(@RequestParam(value = "locinJobId") @NotBlank @Size(max = 32) String locinJobId,
            @RequestParam(value = "type") @NotBlank @Size(max = 100) String type) {
        return pdaLocinFacade.doRecords(locinJobId, type);
    }
}
