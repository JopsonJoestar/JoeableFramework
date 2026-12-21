package com.joeableframework.ecwms.modules.basedata.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CountryCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CountryEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CountryPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CountryUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.StandardImportParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.CountryRow;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportPreview;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportResult;
import com.joeableframework.ecwms.modules.basedata.facade.ICountryFacade;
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
@RequestMapping("/basedata/country")
@RequiredArgsConstructor
public class CountryController {

    private final ICountryFacade countryFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:BaseData:Country:Page")
    public R<PageResult<CountryRow>> doPageGrid(@Valid @ModelAttribute CountryPageQuery query) {
        return countryFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:BaseData:Country:GetById")
    public R<CountryRow> doGetById(@RequestParam("countryId") @NotBlank String countryId) {
        return countryFacade.doGetById(countryId);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:BaseData:Country:Create")
    @SysLog(value = "新增国别", module = "国别管理")
    public R<String> doCreate(@Valid @RequestBody CountryCreateParam param) {
        return countryFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:BaseData:Country:UpdateById")
    @SysLog(value = "修改国别", module = "国别管理")
    public R<String> doUpdateById(@Valid @RequestBody CountryUpdateParam param) {
        return countryFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Ecwms:BaseData:Country:Enabled")
    @SysLog(value = "启停国别", module = "国别管理")
    public R<Boolean> doEnabledById(@Valid @RequestBody CountryEnabledParam param) {
        return countryFacade.doEnabledById(param);
    }

    @GetMapping("/options")
    @HasPermission("Ecwms:BaseData:Country:Options")
    public R<PageResult<BaseOption>> doOptions(@Valid @ModelAttribute BaseOptionQuery query) {
        return countryFacade.doOptions(query);
    }

    @GetMapping("/import-preview")
    @HasPermission("Ecwms:BaseData:Country:ImportPreview")
    public R<StandardImportPreview> doImportPreview() {
        return countryFacade.doImportPreview();
    }

    @PostMapping(RequestPathConstant.IMPORT)
    @HasPermission("Ecwms:BaseData:Country:Import")
    @SysLog(value = "导入内置国别", module = "国别管理")
    public R<StandardImportResult> doImport(@Valid @RequestBody StandardImportParam param) {
        return countryFacade.doImport(param);
    }
}
