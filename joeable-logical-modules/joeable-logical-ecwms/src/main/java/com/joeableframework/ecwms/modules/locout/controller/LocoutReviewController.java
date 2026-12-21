package com.joeableframework.ecwms.modules.locout.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ReviewAutoParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ReviewCancelParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ReviewConfirmParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.ReviewDetail;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.ReviewRow;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutReviewFacade;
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

@RestController
@RequestMapping("/locout/job-review")
@RequiredArgsConstructor
public class LocoutReviewController {

    private final ILocoutReviewFacade locoutReviewFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Locout:JobReview:Page")
    public R<PageResult<ReviewRow>> doPageGrid(@Valid @ModelAttribute ExecutionPageQuery param) {
        return R.ok(locoutReviewFacade.doPageGrid(param));
    }

    @GetMapping("/scan-job")
    @HasPermission("Ecwms:Locout:JobReview:ScanJob")
    public R<ReviewDetail> doScanJob(
            @RequestParam("warehouseId") @NotBlank @Size(max = 32) String warehouseId,
            @RequestParam("locoutJobNo") @NotBlank @Size(max = 80) String locoutJobNo) {
        return R.ok(locoutReviewFacade.doScanJob(warehouseId, locoutJobNo));
    }

    @PostMapping("/confirm")
    @HasPermission("Ecwms:Locout:JobReview:Confirm")
    @SysLog(value = "打包复核", module = "出库管理")
    public R<Void> doConfirm(@Valid @RequestBody ReviewConfirmParam param) {
        locoutReviewFacade.doConfirm(param);
        return R.ok();
    }

    @PostMapping("/auto")
    @HasPermission("Ecwms:Locout:JobReview:Auto")
    @SysLog(value = "自动复核", module = "出库管理")
    public R<Void> doAuto(@Valid @RequestBody ReviewAutoParam param) {
        locoutReviewFacade.doAuto(param);
        return R.ok();
    }

    @PostMapping("/cancel")
    @HasPermission("Ecwms:Locout:JobReview:Cancel")
    @SysLog(value = "撤销复核", module = "出库管理")
    public R<Void> doCancel(@Valid @RequestBody ReviewCancelParam param) {
        locoutReviewFacade.doCancel(param);
        return R.ok();
    }
}
