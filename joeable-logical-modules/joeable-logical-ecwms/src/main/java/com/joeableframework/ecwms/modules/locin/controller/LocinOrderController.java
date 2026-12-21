package com.joeableframework.ecwms.modules.locin.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuCatalogQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.ExtFieldConfigRow;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuCatalogDetail;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderActionParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderAuditParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderCreateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderPageQuery;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderUpdateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinOrderDetail;
import com.joeableframework.ecwms.modules.locin.facade.ILocinOrderFacade;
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
@RequestMapping("/locin/order")
@RequiredArgsConstructor
public class LocinOrderController {

    private final ILocinOrderFacade locinOrderFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Locin:Order:Page")
    public R<PageResult<LocinOrderDetail>> doPageGrid(@Valid @ModelAttribute LocinOrderPageQuery query) {
        return locinOrderFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:Locin:Order:GetById")
    public R<LocinOrderDetail> doGetById(
            @RequestParam("locinOrderId") @NotBlank @Size(max = 32) String locinOrderId,
            @RequestParam(value = "edit", defaultValue = "false") boolean edit) {
        return locinOrderFacade.doGetById(locinOrderId, edit);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:Locin:Order:Create")
    @SysLog(value = "新增入库订单", module = "入库订单")
    public R<String> doCreate(@Valid @RequestBody LocinOrderCreateParam param) {
        return locinOrderFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:Locin:Order:UpdateById")
    @SysLog(value = "修改入库订单", module = "入库订单")
    public R<String> doUpdateById(@Valid @RequestBody LocinOrderUpdateParam param) {
        return locinOrderFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.AUDIT)
    @HasPermission("Ecwms:Locin:Order:Audit")
    @SysLog(value = "审核或撤审入库订单", module = "入库订单")
    public R<Void> doAuditById(@Valid @RequestBody LocinOrderAuditParam param) {
        return locinOrderFacade.doAuditById(param);
    }

    @PostMapping("/void")
    @HasPermission("Ecwms:Locin:Order:Void")
    @SysLog(value = "作废入库订单", module = "入库订单")
    public R<Void> doVoid(@Valid @RequestBody LocinOrderActionParam param) {
        return locinOrderFacade.doVoid(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Ecwms:Locin:Order:DeleteById")
    @SysLog(value = "删除入库订单", module = "入库订单")
    public R<Void> doDeleteById(@Valid @RequestBody LocinOrderActionParam param) {
        return locinOrderFacade.doDeleteById(param);
    }

    @GetMapping("/available-items")
    @HasPermission("Ecwms:Locin:Order:AvailableItems")
    public R<LocinOrderDetail> doAvailableItems(@RequestParam("locinOrderId") @NotBlank @Size(max = 32) String locinOrderId) {
        return locinOrderFacade.doAvailableItems(locinOrderId);
    }

    @GetMapping("/options")
    @HasPermission("Ecwms:Locin:Order:Options")
    public R<PageResult<BaseOption>> doOptions(@Valid @ModelAttribute LocinOrderPageQuery query) {
        return locinOrderFacade.doOptions(query);
    }

    @GetMapping("/partners")
    @HasPermission("Ecwms:Locin:Order:Partners")
    public R<PageResult<BaseOption>> doPartners(@Valid @ModelAttribute BaseOptionQuery query) {
        return locinOrderFacade.doPartners(query);
    }

    @GetMapping("/fields")
    @HasPermission("Ecwms:Locin:Order:Fields")
    public R<List<ExtFieldConfigRow>> doFields(
            @RequestParam("warehouseId") @NotBlank @Size(max = 32) String warehouseId,
            @RequestParam("entrusterId") @NotBlank @Size(max = 32) String entrusterId) {
        return locinOrderFacade.doFields(warehouseId, entrusterId);
    }

    @GetMapping("/product")
    @HasPermission("Ecwms:Locin:Order:Product")
    public R<SkuCatalogDetail> doProduct(@Valid @ModelAttribute SkuCatalogQuery query) {
        return locinOrderFacade.doProduct(query);
    }
}
