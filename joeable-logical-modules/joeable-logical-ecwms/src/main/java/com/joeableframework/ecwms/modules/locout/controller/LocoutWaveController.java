package com.joeableframework.ecwms.modules.locout.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.WaveAuditParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.WaveCancelParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.WaveGroupParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.PickRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.WaveJobRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.WavePreview;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.WaveRow;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutWaveFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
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
@RequestMapping("/locout/job-wave")
@RequiredArgsConstructor
public class LocoutWaveController {

    private final ILocoutWaveFacade locoutWaveFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Locout:JobWave:Page")
    public R<PageResult<WaveRow>> doPageGrid(@Valid @ModelAttribute ExecutionPageQuery param) {
        return R.ok(locoutWaveFacade.doPageGrid(param));
    }

    @GetMapping("/candidates")
    @HasPermission("Ecwms:Locout:JobWave:Candidates")
    public R<PageResult<WaveJobRow>> doListCandidates(@Valid @ModelAttribute ExecutionPageQuery param) {
        return R.ok(locoutWaveFacade.doListCandidates(param));
    }

    @PostMapping("/preview")
    @HasPermission("Ecwms:Locout:JobWave:Preview")
    @SysLog(value = "预览波次分组", module = "出库管理")
    public R<List<WavePreview>> doPreview(@Valid @RequestBody WaveGroupParam param) {
        return R.ok(locoutWaveFacade.doPreview(param));
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:Locout:JobWave:Create")
    @SysLog(value = "创建拣货波次", module = "出库管理")
    public R<List<String>> doCreate(@Valid @RequestBody WaveGroupParam param) {
        return R.ok(locoutWaveFacade.doCreate(param));
    }

    @PostMapping(RequestPathConstant.AUDIT)
    @HasPermission("Ecwms:Locout:JobWave:Audit")
    @SysLog(value = "审核拣货波次", module = "出库管理")
    public R<Void> doAuditById(@Valid @RequestBody WaveAuditParam param) {
        locoutWaveFacade.doAuditById(param);
        return R.ok();
    }

    @PostMapping("/cancel")
    @HasPermission("Ecwms:Locout:JobWave:Cancel")
    @SysLog(value = "作废波次", module = "出库管理")
    public R<Void> doCancel(@Valid @RequestBody WaveCancelParam param) {
        locoutWaveFacade.doCancel(param);
        return R.ok();
    }

    @GetMapping("/pick-items")
    @HasPermission("Ecwms:Locout:JobWave:PickItems")
    public R<List<PickRow>> doListPickItems(
            @RequestParam("warehouseId") @NotBlank @Size(max = 32) String warehouseId,
            @RequestParam("locoutJobWaveId") @NotBlank @Size(max = 32) String locoutJobWaveId) {
        return R.ok(locoutWaveFacade.doListPickItems(warehouseId, locoutJobWaveId));
    }
}
