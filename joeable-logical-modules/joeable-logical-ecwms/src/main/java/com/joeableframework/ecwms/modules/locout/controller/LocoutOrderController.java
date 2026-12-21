package com.joeableframework.ecwms.modules.locout.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuCatalogQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.ExtFieldConfigRow;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuCatalogDetail;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderActionParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderAuditParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderBatchParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderCreateParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderUpdateParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutOrderDetail;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutOrderFacade;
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
@RequestMapping("/locout/order")
@RequiredArgsConstructor
public class LocoutOrderController {

    private final ILocoutOrderFacade locoutOrderFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Locout:Order:Page")
    public R<PageResult<LocoutOrderDetail>> doPageGrid(@Valid @ModelAttribute LocoutOrderPageQuery query) {
        return locoutOrderFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:Locout:Order:GetById")
    public R<LocoutOrderDetail> doGetById(
            @RequestParam("locoutOrderId") @NotBlank @Size(max = 32) String locoutOrderId,
            @RequestParam(value = "edit", defaultValue = "false") boolean edit) {
        return locoutOrderFacade.doGetById(locoutOrderId, edit);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:Locout:Order:Create")
    @SysLog(value = "新增出库订单", module = "出库订单")
    public R<String> doCreate(@Valid @RequestBody LocoutOrderCreateParam param) {
        return locoutOrderFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:Locout:Order:UpdateById")
    @SysLog(value = "修改出库订单", module = "出库订单")
    public R<String> doUpdateById(@Valid @RequestBody LocoutOrderUpdateParam param) {
        return locoutOrderFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.AUDIT)
    @HasPermission("Ecwms:Locout:Order:Audit")
    @SysLog(value = "审核或撤审出库订单", module = "出库订单")
    public R<Void> doAuditById(@Valid @RequestBody LocoutOrderAuditParam param) {
        return locoutOrderFacade.doAuditById(param);
    }

    @PostMapping("/void")
    @HasPermission("Ecwms:Locout:Order:Void")
    @SysLog(value = "作废出库订单", module = "出库订单")
    public R<Void> doVoid(@Valid @RequestBody LocoutOrderActionParam param) {
        return locoutOrderFacade.doVoid(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Ecwms:Locout:Order:DeleteById")
    @SysLog(value = "删除出库订单", module = "出库订单")
    public R<Void> doDeleteById(@Valid @RequestBody LocoutOrderActionParam param) {
        return locoutOrderFacade.doDeleteById(param);
    }

    @GetMapping("/available-items")
    @HasPermission("Ecwms:Locout:Order:AvailableItems")
    public R<LocoutOrderDetail> doAvailableItems(@RequestParam("locoutOrderId") @NotBlank @Size(max = 32) String locoutOrderId) {
        return locoutOrderFacade.doAvailableItems(locoutOrderId);
    }

    @GetMapping("/options")
    @HasPermission("Ecwms:Locout:Order:Options")
    public R<PageResult<BaseOption>> doOptions(@Valid @ModelAttribute LocoutOrderPageQuery query) {
        return locoutOrderFacade.doOptions(query);
    }

    @GetMapping("/partners")
    @HasPermission("Ecwms:Locout:Order:Partners")
    public R<PageResult<BaseOption>> doPartners(@Valid @ModelAttribute BaseOptionQuery query) {
        return locoutOrderFacade.doPartners(query);
    }

    @GetMapping("/fields")
    @HasPermission("Ecwms:Locout:Order:Fields")
    public R<List<ExtFieldConfigRow>> doFields(
            @RequestParam("warehouseId") @NotBlank @Size(max = 32) String warehouseId,
            @RequestParam("entrusterId") @NotBlank @Size(max = 32) String entrusterId) {
        return locoutOrderFacade.doFields(warehouseId, entrusterId);
    }

    @GetMapping("/product")
    @HasPermission("Ecwms:Locout:Order:Product")
    public R<SkuCatalogDetail> doProduct(@Valid @ModelAttribute SkuCatalogQuery query) {
        return locoutOrderFacade.doProduct(query);
    }

    @PostMapping("/batch-audit")
    @HasPermission("Ecwms:Locout:Order:BatchAudit")
    @SysLog(value = "批量审核出库订单", module = "出库订单")
    public R<Void> doBatchAudit(@Valid @RequestBody LocoutOrderBatchParam param) {
        return locoutOrderFacade.doBatchAudit(param);
    }
}
