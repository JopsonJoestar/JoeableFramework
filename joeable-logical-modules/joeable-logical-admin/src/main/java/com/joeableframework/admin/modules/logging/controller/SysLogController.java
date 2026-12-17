package com.joeableframework.admin.modules.logging.controller;

import com.joeableframework.admin.common.validation.RequiredId;
import com.joeableframework.admin.modules.logging.domain.dto.param.SysLogPageQuery;
import com.joeableframework.admin.modules.logging.domain.dto.result.SysLogDetail;
import com.joeableframework.admin.modules.logging.domain.dto.result.SysLogRow;
import com.joeableframework.admin.modules.logging.facade.ISysLogFacade;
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
@RequestMapping("/logging/sys-log")
@RequiredArgsConstructor
public class SysLogController {

    private final ISysLogFacade sysLogFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Admin:Logging:SysLog:Page")
    public R<PageResult<SysLogRow>> doPageGrid(@Valid @ModelAttribute SysLogPageQuery query) {
        if (query.getStartTime() != null && query.getEndTime() != null
                && !query.getStartTime().isBefore(query.getEndTime())) {
            throw new InvalidArgumentException("startTime", "开始时间必须早于结束时间");
        }
        return R.ok(sysLogFacade.doPageGrid(query));
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Admin:Logging:SysLog:GetById")
    public R<SysLogDetail> doGetById(@RequestParam("sysLogId") @RequiredId String sysLogId) {
        return R.ok(sysLogFacade.doGetById(sysLogId));
    }
}
