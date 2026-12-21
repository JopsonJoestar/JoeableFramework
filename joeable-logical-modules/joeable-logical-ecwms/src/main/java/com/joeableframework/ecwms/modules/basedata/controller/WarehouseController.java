package com.joeableframework.ecwms.modules.basedata.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehousePageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.WarehouseRow;
import com.joeableframework.ecwms.modules.basedata.facade.IWarehouseFacade;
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
@RequestMapping("/basedata/warehouse")
@RequiredArgsConstructor
public class WarehouseController {

    private final IWarehouseFacade warehouseFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:BaseData:Warehouse:Page")
    public R<PageResult<WarehouseRow>> doPageGrid(@Valid @ModelAttribute WarehousePageQuery query) {
        return warehouseFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:BaseData:Warehouse:GetById")
    public R<WarehouseRow> doGetById(@RequestParam("warehouseId") @NotBlank @Size(max = 32) String warehouseId) {
        return warehouseFacade.doGetById(warehouseId);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:BaseData:Warehouse:Create")
    @SysLog(value = "新增仓库", module = "仓库管理")
    public R<String> doCreate(@Valid @RequestBody WarehouseCreateParam param) {
        return warehouseFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:BaseData:Warehouse:UpdateById")
    @SysLog(value = "修改仓库", module = "仓库管理")
    public R<String> doUpdateById(@Valid @RequestBody WarehouseUpdateParam param) {
        return warehouseFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Ecwms:BaseData:Warehouse:Enabled")
    @SysLog(value = "启停仓库", module = "仓库管理")
    public R<Boolean> doEnabledById(@Valid @RequestBody WarehouseEnabledParam param) {
        return warehouseFacade.doEnabledById(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Ecwms:BaseData:Warehouse:DeleteById")
    @SysLog(value = "删除仓库", module = "仓库管理")
    public R<Void> doDeleteById(@Valid @RequestBody WarehouseDeleteParam param) {
        return warehouseFacade.doDeleteById(param);
    }

    @GetMapping("/options")
    @HasPermission("Ecwms:BaseData:Warehouse:Options")
    public R<PageResult<BaseOption>> doOptions(@Valid @ModelAttribute BaseOptionQuery query) {
        return warehouseFacade.doOptions(query);
    }
}
