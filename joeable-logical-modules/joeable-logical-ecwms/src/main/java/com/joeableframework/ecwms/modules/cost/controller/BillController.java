package com.joeableframework.ecwms.modules.cost.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillActionParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillAdjustParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillManualParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillPageQuery;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillDetail;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillManualOption;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillRow;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillTrace;
import com.joeableframework.ecwms.modules.cost.facade.IBillFacade;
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

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/cost/bill")
@RequiredArgsConstructor
public class BillController {

    private final IBillFacade billFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Cost:Bill:Page")
    public R<PageResult<BillRow>> doPageGrid(@Valid @ModelAttribute BillPageQuery param) {
        return R.ok(billFacade.doPageGrid(param));
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:Cost:Bill:GetById")
    public R<BillDetail> doGetById(
            @RequestParam("costId") @NotBlank @Size(max = 32) String costId) {
        return R.ok(billFacade.doGetById(costId));
    }

    @GetMapping("/trace")
    @HasPermission("Ecwms:Cost:Bill:Trace")
    public R<BillTrace> doTrace(
            @RequestParam("costItemId") @NotBlank @Size(max = 32) String costItemId) {
        return R.ok(billFacade.doTrace(costItemId));
    }

    @GetMapping("/manual-options")
    @HasPermission("Ecwms:Cost:Bill:ManualOptions")
    public R<List<BillManualOption>> doManualOptions(
            @RequestParam("costContractId") @NotBlank @Size(max = 32) String costContractId,
            @RequestParam("date") LocalDate date) {
        return R.ok(billFacade.doManualOptions(costContractId, date));
    }

    @PostMapping("/manual")
    @HasPermission("Ecwms:Cost:Bill:Manual")
    @SysLog(value = "补录手工费用", module = "费用管理")
    public R<String> doManual(@Valid @RequestBody BillManualParam param) {
        return R.ok(billFacade.doManual(param));
    }

    @PostMapping("/adjust")
    @HasPermission("Ecwms:Cost:Bill:Adjust")
    @SysLog(value = "创建差额调整单", module = "费用管理")
    public R<String> doAdjust(@Valid @RequestBody BillAdjustParam param) {
        return R.ok(billFacade.doAdjust(param));
    }

    @PostMapping(RequestPathConstant.AUDIT)
    @HasPermission("Ecwms:Cost:Bill:Audit")
    @SysLog(value = "审核费用", module = "费用管理")
    public R<Void> doAuditById(@Valid @RequestBody BillActionParam param) {
        billFacade.doAuditById(param);
        return R.ok();
    }

    @PostMapping("/reconcile")
    @HasPermission("Ecwms:Cost:Bill:Reconcile")
    @SysLog(value = "登记待客户确认", module = "费用管理")
    public R<Void> doReconcile(@Valid @RequestBody BillActionParam param) {
        billFacade.doReconcile(param);
        return R.ok();
    }

    @PostMapping("/dispute")
    @HasPermission("Ecwms:Cost:Bill:Dispute")
    @SysLog(value = "登记客户异议", module = "费用管理")
    public R<Void> doDispute(@Valid @RequestBody BillActionParam param) {
        billFacade.doDispute(param);
        return R.ok();
    }

    @PostMapping("/confirm")
    @HasPermission("Ecwms:Cost:Bill:Confirm")
    @SysLog(value = "客户确认费用", module = "费用管理")
    public R<Void> doConfirm(@Valid @RequestBody BillActionParam param) {
        billFacade.doConfirm(param);
        return R.ok();
    }

    @PostMapping("/cancel")
    @HasPermission("Ecwms:Cost:Bill:Cancel")
    @SysLog(value = "作废暂存费用单", module = "费用管理")
    public R<Void> doCancel(@Valid @RequestBody BillActionParam param) {
        billFacade.doCancel(param);
        return R.ok();
    }
}
