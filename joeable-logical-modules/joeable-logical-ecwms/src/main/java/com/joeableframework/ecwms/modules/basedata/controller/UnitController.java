package com.joeableframework.ecwms.modules.basedata.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.StandardImportParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitConvertParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportPreview;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.UnitRow;
import com.joeableframework.ecwms.modules.basedata.facade.IUnitFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/basedata/unit")
@RequiredArgsConstructor
public class UnitController {

    private final IUnitFacade unitFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:BaseData:Unit:Page")
    public R<PageResult<UnitRow>> doPageGrid(@Valid @ModelAttribute UnitPageQuery query) {
        return unitFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:BaseData:Unit:GetById")
    public R<UnitRow> doGetById(@RequestParam("unitId") @NotBlank String unitId) {
        return unitFacade.doGetById(unitId);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:BaseData:Unit:Create")
    @SysLog(value = "新增计量单位", module = "计量单位管理")
    public R<String> doCreate(@Valid @RequestBody UnitCreateParam param) {
        return unitFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:BaseData:Unit:UpdateById")
    @SysLog(value = "修改计量单位", module = "计量单位管理")
    public R<String> doUpdateById(@Valid @RequestBody UnitUpdateParam param) {
        return unitFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Ecwms:BaseData:Unit:Enabled")
    @SysLog(value = "启停计量单位", module = "计量单位管理")
    public R<Boolean> doEnabledById(@Valid @RequestBody UnitEnabledParam param) {
        return unitFacade.doEnabledById(param);
    }

    @PostMapping("/convert")
    @HasPermission("Ecwms:BaseData:Unit:Convert")
    public R<String> doConvert(@Valid @RequestBody UnitConvertParam param) {
        return unitFacade.doConvert(param);
    }

    @GetMapping("/options")
    @HasPermission("Ecwms:BaseData:Unit:Options")
    public R<PageResult<BaseOption>> doOptions(@Valid @ModelAttribute BaseOptionQuery query) {
        return unitFacade.doOptions(query);
    }

    @GetMapping("/import-preview")
    @HasPermission("Ecwms:BaseData:Unit:ImportPreview")
    public R<StandardImportPreview> doImportPreview() {
        return unitFacade.doImportPreview();
    }

    @PostMapping(RequestPathConstant.IMPORT)
    @HasPermission("Ecwms:BaseData:Unit:Import")
    @SysLog(value = "导入内置计量单位", module = "计量单位管理")
    public R<StandardImportResult> doImport(@Valid @RequestBody StandardImportParam param) {
        return unitFacade.doImport(param);
    }
}
