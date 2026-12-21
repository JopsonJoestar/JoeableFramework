package com.joeableframework.ecwms.modules.basedata.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackConvertParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.PackRow;
import com.joeableframework.ecwms.modules.basedata.facade.IPackFacade;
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

import java.math.BigDecimal;

@RestController
@RequestMapping("/basedata/pack")
@RequiredArgsConstructor
public class PackController {

    private final IPackFacade packFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:BaseData:Pack:Page")
    public R<PageResult<PackRow>> doPageGrid(@Valid @ModelAttribute PackPageQuery query) {
        return packFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:BaseData:Pack:GetById")
    public R<PackRow> doGetById(@RequestParam("packId") @NotBlank @Size(max = 32) String packId) {
        return packFacade.doGetById(packId);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:BaseData:Pack:Create")
    @SysLog(value = "新增包装", module = "包装管理")
    public R<String> doCreate(@Valid @RequestBody PackCreateParam param) {
        return packFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:BaseData:Pack:UpdateById")
    @SysLog(value = "修改包装", module = "包装管理")
    public R<String> doUpdateById(@Valid @RequestBody PackUpdateParam param) {
        return packFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Ecwms:BaseData:Pack:Enabled")
    @SysLog(value = "启停包装", module = "包装管理")
    public R<Boolean> doEnabledById(@Valid @RequestBody PackEnabledParam param) {
        return packFacade.doEnabledById(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Ecwms:BaseData:Pack:DeleteById")
    @SysLog(value = "删除包装", module = "包装管理")
    public R<Void> doDeleteById(@Valid @RequestBody PackDeleteParam param) {
        return packFacade.doDeleteById(param);
    }

    @PostMapping("/convert")
    @HasPermission("Ecwms:BaseData:Pack:Convert")
    public R<BigDecimal> doConvert(@Valid @RequestBody PackConvertParam param) {
        return packFacade.doConvert(param);
    }

    @GetMapping("/options")
    @HasPermission("Ecwms:BaseData:Pack:Options")
    public R<PageResult<BaseOption>> doOptions(@Valid @ModelAttribute BaseOptionQuery query) {
        return packFacade.doOptions(query);
    }
}
