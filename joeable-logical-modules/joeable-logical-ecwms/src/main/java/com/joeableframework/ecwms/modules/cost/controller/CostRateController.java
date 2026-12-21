package com.joeableframework.ecwms.modules.cost.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateActionParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateAuditParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateCreateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateEnabledParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRatePageQuery;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateSimulateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateUpdateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostRateDetail;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostRateOption;
import com.joeableframework.ecwms.modules.cost.engine.pricing.CostPriceEngine;
import com.joeableframework.ecwms.modules.cost.facade.ICostRateFacade;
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

@RestController
@RequestMapping("/cost/rate")
@RequiredArgsConstructor
public class CostRateController {

    private final ICostRateFacade costRateFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Cost:Rate:Page")
    public R<PageResult<CostRateDetail>> doPageGrid(@Valid @ModelAttribute CostRatePageQuery query) {
        return costRateFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:Cost:Rate:GetById")
    public R<CostRateDetail> doGetById(
            @RequestParam("costRateId") @NotBlank @Size(max = 32) String costRateId) {
        return costRateFacade.doGetById(costRateId);
    }

    @GetMapping("/options")
    @HasPermission("Ecwms:Cost:Rate:Options")
    public R<PageResult<CostRateOption>> doOptions(@Valid @ModelAttribute CostRatePageQuery query) {
        return costRateFacade.doOptions(query);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:Cost:Rate:Create")
    @SysLog(value = "新增费率", module = "费率管理")
    public R<String> doCreate(@Valid @RequestBody CostRateCreateParam param) {
        return costRateFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:Cost:Rate:UpdateById")
    @SysLog(value = "修改费率", module = "费率管理")
    public R<String> doUpdateById(@Valid @RequestBody CostRateUpdateParam param) {
        return costRateFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Ecwms:Cost:Rate:Enabled")
    @SysLog(value = "启停费率", module = "费率管理")
    public R<Void> doEnabledById(@Valid @RequestBody CostRateEnabledParam param) {
        return costRateFacade.doEnabledById(param);
    }

    @PostMapping(RequestPathConstant.AUDIT)
    @HasPermission("Ecwms:Cost:Rate:Audit")
    @SysLog(value = "审核或撤审费率", module = "费率管理")
    public R<Void> doAuditById(@Valid @RequestBody CostRateAuditParam param) {
        return costRateFacade.doAuditById(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Ecwms:Cost:Rate:DeleteById")
    @SysLog(value = "删除费率", module = "费率管理")
    public R<Void> doDeleteById(@Valid @RequestBody CostRateActionParam param) {
        return costRateFacade.doDeleteById(param);
    }

    @PostMapping("/simulate")
    @HasPermission("Ecwms:Cost:Rate:Simulate")
    @SysLog(value = "试算费率", module = "费率管理")
    public R<CostPriceEngine.Price> doSimulate(@Valid @RequestBody CostRateSimulateParam param) {
        return costRateFacade.doSimulate(param);
    }
}
