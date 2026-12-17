package com.joeableframework.admin.modules.logging.facade;

import com.joeableframework.admin.modules.logging.domain.dto.param.SysLoginLogPageQuery;
import com.joeableframework.admin.modules.logging.domain.dto.result.SysLoginLogDetail;
import com.joeableframework.admin.modules.logging.domain.dto.result.SysLoginLogRow;
import com.joeableframework.core.domain.page.PageResult;

public interface ISysLoginLogFacade {

    PageResult<SysLoginLogRow> doPageGrid(SysLoginLogPageQuery query);

    SysLoginLogDetail doGetById(String sysLoginLogId);
}
