package com.joeableframework.admin.modules.logging.facade;

import com.joeableframework.admin.modules.logging.domain.dto.param.SysLogPageQuery;
import com.joeableframework.admin.modules.logging.domain.dto.result.SysLogDetail;
import com.joeableframework.admin.modules.logging.domain.dto.result.SysLogRow;
import com.joeableframework.core.domain.page.PageResult;

public interface ISysLogFacade {

    PageResult<SysLogRow> doPageGrid(SysLogPageQuery query);

    SysLogDetail doGetById(String sysLogId);
}
