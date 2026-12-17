package com.joeableframework.admin.modules.logging.controller;

import com.joeableframework.admin.common.validation.RequiredId;
import com.joeableframework.admin.modules.logging.domain.dto.param.SysLoginLogPageQuery;
import com.joeableframework.admin.modules.logging.domain.dto.result.SysLoginLogDetail;
import com.joeableframework.admin.modules.logging.domain.dto.result.SysLoginLogRow;
import com.joeableframework.admin.modules.logging.facade.ISysLoginLogFacade;
import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.exception.InvalidArgumentException;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/logging/sys-login-log")
@RequiredArgsConstructor
public class SysLoginLogController {

    private final ISysLoginLogFacade sysLoginLogFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Admin:Logging:SysLoginLog:Page")
    public R<PageResult<SysLoginLogRow>> doPageGrid(@Valid @ModelAttribute SysLoginLogPageQuery query) {
        if (query.getStartTime() != null && query.getEndTime() != null
                && !query.getStartTime().isBefore(query.getEndTime())) {
            throw new InvalidArgumentException("startTime", "开始时间必须早于结束时间");
        }
        return R.ok(sysLoginLogFacade.doPageGrid(query));
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Admin:Logging:SysLoginLog:GetById")
    public R<SysLoginLogDetail> doGetById(@RequestParam("sysLoginLogId") @RequiredId String sysLoginLogId) {
        return R.ok(sysLoginLogFacade.doGetById(sysLoginLogId));
    }
}
