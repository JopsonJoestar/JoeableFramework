package com.joeableframework.ecwms.modules.basedata.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZoneCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZoneDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZoneEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZonePageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZoneUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.WareZoneRow;
import com.joeableframework.ecwms.modules.basedata.facade.IWareZoneFacade;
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
@RequestMapping("/basedata/ware-zone")
@RequiredArgsConstructor
public class WareZoneController {

    private final IWareZoneFacade wareZoneFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:BaseData:WareZone:Page")
    public R<PageResult<WareZoneRow>> doPageGrid(@Valid @ModelAttribute WareZonePageQuery query) {
        return wareZoneFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:BaseData:WareZone:GetById")
    public R<WareZoneRow> doGetById(@RequestParam("wareZoneId") @NotBlank @Size(max = 32) String wareZoneId) {
        return wareZoneFacade.doGetById(wareZoneId);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:BaseData:WareZone:Create")
    @SysLog(value = "新增库区", module = "库区管理")
    public R<String> doCreate(@Valid @RequestBody WareZoneCreateParam param) {
        return wareZoneFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:BaseData:WareZone:UpdateById")
    @SysLog(value = "修改库区", module = "库区管理")
    public R<String> doUpdateById(@Valid @RequestBody WareZoneUpdateParam param) {
        return wareZoneFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Ecwms:BaseData:WareZone:Enabled")
    @SysLog(value = "启停库区", module = "库区管理")
    public R<Boolean> doEnabledById(@Valid @RequestBody WareZoneEnabledParam param) {
        return wareZoneFacade.doEnabledById(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Ecwms:BaseData:WareZone:DeleteById")
    @SysLog(value = "删除库区", module = "库区管理")
    public R<Void> doDeleteById(@Valid @RequestBody WareZoneDeleteParam param) {
        return wareZoneFacade.doDeleteById(param);
    }

    @GetMapping("/options")
    @HasPermission("Ecwms:BaseData:WareZone:Options")
    public R<PageResult<BaseOption>> doOptions(@Valid @ModelAttribute BaseOptionQuery query) {
        return wareZoneFacade.doOptions(query);
    }
}
