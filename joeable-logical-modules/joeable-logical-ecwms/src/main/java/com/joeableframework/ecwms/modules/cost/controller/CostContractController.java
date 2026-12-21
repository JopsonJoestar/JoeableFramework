package com.joeableframework.ecwms.modules.cost.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractActionParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractAuditParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractCreateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractEnabledParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractPageQuery;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractUpdateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostContractDetail;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostContractOption;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostContractPeriod;
import com.joeableframework.ecwms.modules.cost.facade.ICostContractFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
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
@RequestMapping("/cost/contract")
@RequiredArgsConstructor
public class CostContractController {

    private final ICostContractFacade costContractFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Cost:Contract:Page")
    public R<PageResult<CostContractDetail>> doPageGrid(@Valid @ModelAttribute CostContractPageQuery query) {
        return costContractFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:Cost:Contract:GetById")
    public R<CostContractDetail> doGetById(
            @RequestParam("costContractId") @NotBlank @Size(max = 32) String costContractId) {
        return costContractFacade.doGetById(costContractId);
    }

    @GetMapping("/options")
    @HasPermission("Ecwms:Cost:Contract:Options")
    public R<List<CostContractOption>> doOptions(
            @RequestParam("warehouseId") @NotBlank @Size(max = 32) String warehouseId) {
        return costContractFacade.doOptions(warehouseId);
    }

    @GetMapping("/partners")
    @HasPermission("Ecwms:Cost:Contract:Partners")
    public R<PageResult<BaseOption>> doPartners(@Valid @ModelAttribute BaseOptionQuery query) {
        return costContractFacade.doPartners(query);
    }

    @GetMapping("/periods")
    @HasPermission("Ecwms:Cost:Contract:Periods")
    public R<CostContractPeriod> doPeriods(
            @RequestParam("costContractId") @NotBlank @Size(max = 32) String costContractId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return costContractFacade.doPeriods(costContractId, date);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:Cost:Contract:Create")
    @SysLog(value = "新增合同", module = "合同管理")
    public R<String> doCreate(@Valid @RequestBody CostContractCreateParam param) {
        return costContractFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:Cost:Contract:UpdateById")
    @SysLog(value = "修改合同", module = "合同管理")
    public R<String> doUpdateById(@Valid @RequestBody CostContractUpdateParam param) {
        return costContractFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Ecwms:Cost:Contract:Enabled")
    @SysLog(value = "启停合同", module = "合同管理")
    public R<Void> doEnabledById(@Valid @RequestBody CostContractEnabledParam param) {
        return costContractFacade.doEnabledById(param);
    }

    @PostMapping(RequestPathConstant.AUDIT)
    @HasPermission("Ecwms:Cost:Contract:Audit")
    @SysLog(value = "审核或撤审合同", module = "合同管理")
    public R<Void> doAuditById(@Valid @RequestBody CostContractAuditParam param) {
        return costContractFacade.doAuditById(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Ecwms:Cost:Contract:DeleteById")
    @SysLog(value = "删除合同", module = "合同管理")
    public R<Void> doDeleteById(@Valid @RequestBody CostContractActionParam param) {
        return costContractFacade.doDeleteById(param);
    }

    @PostMapping("/revise")
    @HasPermission("Ecwms:Cost:Contract:Revise")
    @SysLog(value = "创建新版本合同", module = "合同管理")
    public R<String> doRevise(@Valid @RequestBody CostContractActionParam param) {
        return costContractFacade.doRevise(param);
    }
}
