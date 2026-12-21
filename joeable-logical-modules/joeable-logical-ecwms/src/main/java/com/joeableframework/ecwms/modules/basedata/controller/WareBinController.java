package com.joeableframework.ecwms.modules.basedata.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinBatchCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinBatchUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinCapacityQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.WareBinCapacityResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.WareBinRow;
import com.joeableframework.ecwms.modules.basedata.facade.IWareBinFacade;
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
@RequestMapping("/basedata/ware-bin")
@RequiredArgsConstructor
public class WareBinController {

    private final IWareBinFacade wareBinFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:BaseData:WareBin:Page")
    public R<PageResult<WareBinRow>> doPageGrid(@Valid @ModelAttribute WareBinPageQuery query) {
        return wareBinFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:BaseData:WareBin:GetById")
    public R<WareBinRow> doGetById(@RequestParam("wareBinId") @NotBlank @Size(max = 32) String wareBinId) {
        return wareBinFacade.doGetById(wareBinId);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:BaseData:WareBin:Create")
    @SysLog(value = "新增库位", module = "库位管理")
    public R<String> doCreate(@Valid @RequestBody WareBinCreateParam param) {
        return wareBinFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:BaseData:WareBin:UpdateById")
    @SysLog(value = "修改库位", module = "库位管理")
    public R<String> doUpdateById(@Valid @RequestBody WareBinUpdateParam param) {
        return wareBinFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Ecwms:BaseData:WareBin:Enabled")
    @SysLog(value = "启停库位", module = "库位管理")
    public R<Boolean> doEnabledById(@Valid @RequestBody WareBinEnabledParam param) {
        return wareBinFacade.doEnabledById(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Ecwms:BaseData:WareBin:DeleteById")
    @SysLog(value = "删除库位", module = "库位管理")
    public R<Void> doDeleteById(@Valid @RequestBody WareBinDeleteParam param) {
        return wareBinFacade.doDeleteById(param);
    }

    @PostMapping("/batch-create")
    @HasPermission("Ecwms:BaseData:WareBin:BatchCreate")
    @SysLog(value = "批量新增库位", module = "库位管理")
    public R<Integer> doBatchCreate(@Valid @RequestBody WareBinBatchCreateParam param) {
        return wareBinFacade.doBatchCreate(param);
    }

    @PostMapping("/batch-update")
    @HasPermission("Ecwms:BaseData:WareBin:BatchUpdate")
    @SysLog(value = "批量修改库位", module = "库位管理")
    public R<Integer> doBatchUpdate(@Valid @RequestBody WareBinBatchUpdateParam param) {
        return wareBinFacade.doBatchUpdate(param);
    }

    @GetMapping("/capacity")
    @HasPermission("Ecwms:BaseData:WareBin:Capacity")
    public R<WareBinCapacityResult> doCapacity(@Valid @ModelAttribute WareBinCapacityQuery query) {
        return wareBinFacade.doCapacity(query);
    }

    @GetMapping("/options")
    @HasPermission("Ecwms:BaseData:WareBin:Options")
    public R<PageResult<BaseOption>> doOptions(@Valid @ModelAttribute BaseOptionQuery query) {
        return wareBinFacade.doOptions(query);
    }
}
