package com.joeableframework.ecwms.modules.basedata.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehicleCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehicleDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehicleEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehiclePageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehicleUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.VehicleRow;
import com.joeableframework.ecwms.modules.basedata.facade.IVehicleFacade;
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
@RequestMapping("/basedata/vehicle")
@RequiredArgsConstructor
public class VehicleController {

    private final IVehicleFacade vehicleFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:BaseData:Vehicle:Page")
    public R<PageResult<VehicleRow>> doPageGrid(@Valid @ModelAttribute VehiclePageQuery query) {
        return R.ok(vehicleFacade.doPageGrid(query));
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:BaseData:Vehicle:GetById")
    public R<VehicleRow> doGetById(@RequestParam("vehicleId") @NotBlank @Size(max = 32) String vehicleId) {
        return R.ok(vehicleFacade.doGetById(vehicleId));
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:BaseData:Vehicle:Create")
    @SysLog(value = "新增车辆", module = "车辆管理")
    public R<String> doCreate(@Valid @RequestBody VehicleCreateParam param) {
        return vehicleFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:BaseData:Vehicle:UpdateById")
    @SysLog(value = "修改车辆", module = "车辆管理")
    public R<String> doUpdateById(@Valid @RequestBody VehicleUpdateParam param) {
        return vehicleFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Ecwms:BaseData:Vehicle:Enabled")
    @SysLog(value = "启停车辆", module = "车辆管理")
    public R<Boolean> doEnabledById(@Valid @RequestBody VehicleEnabledParam param) {
        return vehicleFacade.doEnabledById(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Ecwms:BaseData:Vehicle:DeleteById")
    @SysLog(value = "删除车辆", module = "车辆管理")
    public R<Void> doDeleteById(@Valid @RequestBody VehicleDeleteParam param) {
        return vehicleFacade.doDeleteById(param);
    }

    @GetMapping("/identity")
    @HasPermission("Ecwms:BaseData:Vehicle:Identity")
    @SysLog(value = "查看司机证件号码", module = "车辆管理")
    public R<String> doIdentity(@RequestParam("vehicleId") @NotBlank @Size(max = 32) String vehicleId) {
        return R.ok(vehicleFacade.doIdentity(vehicleId));
    }

    @GetMapping("/options")
    @HasPermission("Ecwms:BaseData:Vehicle:Options")
    public R<PageResult<BaseOption>> doOptions(@Valid @ModelAttribute BaseOptionQuery query) {
        return vehicleFacade.doOptions(query);
    }
}
