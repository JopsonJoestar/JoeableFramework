package com.joeableframework.ecwms.modules.basedata.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CurrencyCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CurrencyEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CurrencyPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CurrencyUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.StandardImportParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.CurrencyRow;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportPreview;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportResult;
import com.joeableframework.ecwms.modules.basedata.facade.ICurrencyFacade;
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
@RequestMapping("/basedata/currency")
@RequiredArgsConstructor
public class CurrencyController {

    private final ICurrencyFacade currencyFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:BaseData:Currency:Page")
    public R<PageResult<CurrencyRow>> doPageGrid(@Valid @ModelAttribute CurrencyPageQuery query) {
        return currencyFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:BaseData:Currency:GetById")
    public R<CurrencyRow> doGetById(@RequestParam("currencyId") @NotBlank String currencyId) {
        return currencyFacade.doGetById(currencyId);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:BaseData:Currency:Create")
    @SysLog(value = "新增币别", module = "币别管理")
    public R<String> doCreate(@Valid @RequestBody CurrencyCreateParam param) {
        return currencyFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:BaseData:Currency:UpdateById")
    @SysLog(value = "修改币别", module = "币别管理")
    public R<String> doUpdateById(@Valid @RequestBody CurrencyUpdateParam param) {
        return currencyFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Ecwms:BaseData:Currency:Enabled")
    @SysLog(value = "启停币别", module = "币别管理")
    public R<Boolean> doEnabledById(@Valid @RequestBody CurrencyEnabledParam param) {
        return currencyFacade.doEnabledById(param);
    }

    @GetMapping("/options")
    @HasPermission("Ecwms:BaseData:Currency:Options")
    public R<PageResult<BaseOption>> doOptions(@Valid @ModelAttribute BaseOptionQuery query) {
        return currencyFacade.doOptions(query);
    }

    @GetMapping("/import-preview")
    @HasPermission("Ecwms:BaseData:Currency:ImportPreview")
    public R<StandardImportPreview> doImportPreview() {
        return currencyFacade.doImportPreview();
    }

    @PostMapping(RequestPathConstant.IMPORT)
    @HasPermission("Ecwms:BaseData:Currency:Import")
    @SysLog(value = "导入内置币别", module = "币别管理")
    public R<StandardImportResult> doImport(@Valid @RequestBody StandardImportParam param) {
        return currencyFacade.doImport(param);
    }
}
