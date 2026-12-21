package com.joeableframework.ecwms.modules.basedata.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.common.enums.ExtScopeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.ExtFieldConfigRow;
import com.joeableframework.ecwms.modules.basedata.facade.IExtFieldConfigFacade;
import com.joeableframework.security.annotation.HasAnyPermission;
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
@RequestMapping("/basedata/ext-field-config")
@RequiredArgsConstructor
public class ExtFieldConfigController {

    private final IExtFieldConfigFacade extFieldConfigFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:BaseData:ExtFieldConfig:Page")
    public R<PageResult<ExtFieldConfigRow>> doPageGrid(@Valid @ModelAttribute ExtFieldConfigPageQuery query) {
        return extFieldConfigFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:BaseData:ExtFieldConfig:GetById")
    public R<ExtFieldConfigRow> doGetById(@RequestParam("extFieldConfigId") @NotBlank @Size(max = 32) String extFieldConfigId) {
        return extFieldConfigFacade.doGetById(extFieldConfigId);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:BaseData:ExtFieldConfig:Create")
    @SysLog(value = "新增扩展字段", module = "扩展字段管理")
    public R<String> doCreate(@Valid @RequestBody ExtFieldConfigCreateParam param) {
        return extFieldConfigFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:BaseData:ExtFieldConfig:UpdateById")
    @SysLog(value = "修改扩展字段", module = "扩展字段管理")
    public R<String> doUpdateById(@Valid @RequestBody ExtFieldConfigUpdateParam param) {
        return extFieldConfigFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Ecwms:BaseData:ExtFieldConfig:Enabled")
    @SysLog(value = "启停扩展字段", module = "扩展字段管理")
    public R<Boolean> doEnabledById(@Valid @RequestBody ExtFieldConfigEnabledParam param) {
        return extFieldConfigFacade.doEnabledById(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Ecwms:BaseData:ExtFieldConfig:DeleteById")
    @SysLog(value = "删除扩展字段", module = "扩展字段管理")
    public R<Void> doDeleteById(@Valid @RequestBody ExtFieldConfigDeleteParam param) {
        return extFieldConfigFacade.doDeleteById(param);
    }

    @GetMapping(RequestPathConstant.LIST)
    @HasAnyPermission({"Ecwms:BaseData:ExtFieldConfig:List", "Ecwms:BaseData:Sku:Page", "Ecwms:BaseData:Sku:GetById",
            "Ecwms:BaseData:Sku:Create", "Ecwms:BaseData:Sku:UpdateById"})
    public R<List<ExtFieldConfigRow>> doList(@RequestParam("entrusterId") @NotBlank @Size(max = 32) String entrusterId,
                                                  @RequestParam("extScope") ExtScopeEnum extScope) {
        return extFieldConfigFacade.doList(entrusterId, extScope);
    }
}
