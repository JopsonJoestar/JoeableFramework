package com.joeableframework.admin.modules.basedata.controller;

import com.joeableframework.admin.common.validation.RequiredId;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictItemCreateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictItemEnabledParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictItemUpdateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysDictItemRow;
import com.joeableframework.admin.modules.basedata.facade.ISysDictItemFacade;
import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.security.annotation.HasRole;
import com.joeableframework.security.constant.SecurityConstant;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/basedata/sys-dict-item")
@HasRole(SecurityConstant.ADMINISTRATOR)
@RequiredArgsConstructor
public class SysDictItemController {

    private final ISysDictItemFacade sysDictItemFacade;

    @GetMapping(RequestPathConstant.LIST)
    public R<List<SysDictItemRow>> doListBySysDictId(@RequestParam("sysDictId") @RequiredId String sysDictId) {
        return sysDictItemFacade.doListBySysDictId(sysDictId);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @SysLog(value = "新增字典明细", module = "数据字典")
    public R<String> doCreate(@Valid @RequestBody SysDictItemCreateParam param) {
        return sysDictItemFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @SysLog(value = "修改字典明细", module = "数据字典")
    public R<String> doUpdateById(@Valid @RequestBody SysDictItemUpdateParam param) {
        return sysDictItemFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @SysLog(value = "启停字典明细", module = "数据字典")
    public R<Boolean> doEnabledById(@Valid @RequestBody SysDictItemEnabledParam param) {
        return sysDictItemFacade.doEnabledById(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @SysLog(value = "删除字典明细", module = "数据字典")
    public R<Void> doDeleteById(@RequestParam("sysDictItemId") @RequiredId String sysDictItemId) {
        return sysDictItemFacade.doDeleteById(sysDictItemId);
    }
}
