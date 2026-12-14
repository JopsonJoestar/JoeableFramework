package com.joeableframework.admin.modules.basedata.controller;

import com.joeableframework.admin.common.validation.RequiredId;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictCreateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictEnabledParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictOptionsParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictPageQuery;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictUpdateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysDictOption;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysDictRow;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysDictSyncResult;
import com.joeableframework.admin.modules.basedata.facade.ISysDictFacade;
import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.security.annotation.HasRole;
import com.joeableframework.security.annotation.IsAuthenticated;
import com.joeableframework.security.constant.SecurityConstant;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/basedata/sys-dict")
@RequiredArgsConstructor
public class SysDictController {

    private final ISysDictFacade sysDictFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasRole(SecurityConstant.ADMINISTRATOR)
    public R<PageResult<SysDictRow>> doPageGrid(@Valid @ModelAttribute SysDictPageQuery query) {
        return sysDictFacade.doPageGrid(query);
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasRole(SecurityConstant.ADMINISTRATOR)
    @SysLog(value = "新增字典", module = "数据字典")
    public R<String> doCreate(@Valid @RequestBody SysDictCreateParam param) {
        return sysDictFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasRole(SecurityConstant.ADMINISTRATOR)
    @SysLog(value = "修改字典", module = "数据字典")
    public R<String> doUpdateById(@Valid @RequestBody SysDictUpdateParam param) {
        return sysDictFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasRole(SecurityConstant.ADMINISTRATOR)
    @SysLog(value = "启停字典", module = "数据字典")
    public R<Boolean> doEnabledById(@Valid @RequestBody SysDictEnabledParam param) {
        return sysDictFacade.doEnabledById(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasRole(SecurityConstant.ADMINISTRATOR)
    @SysLog(value = "删除字典", module = "数据字典")
    public R<Void> doDeleteById(@RequestParam("sysDictId") @RequiredId String sysDictId) {
        return sysDictFacade.doDeleteById(sysDictId);
    }

    @PostMapping("/sync")
    @HasRole(SecurityConstant.ADMINISTRATOR)
    @SysLog(value = "同步系统字典", module = "数据字典")
    public R<SysDictSyncResult> doSync() {
        return sysDictFacade.doSync();
    }

    @PostMapping("/options")
    @IsAuthenticated
    public R<Map<String, List<SysDictOption>>> doListOptions(@Valid @RequestBody SysDictOptionsParam param) {
        return sysDictFacade.doListOptions(param);
    }
}
