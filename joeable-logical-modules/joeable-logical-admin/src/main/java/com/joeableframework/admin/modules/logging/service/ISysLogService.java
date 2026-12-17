package com.joeableframework.admin.modules.logging.service;

import com.joeableframework.admin.modules.logging.domain.dto.param.SysLogPageQuery;
import com.joeableframework.admin.modules.logging.domain.entity.SysLog;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.mybatisplus.service.ICrudService;

public interface ISysLogService extends ICrudService<SysLog> {

    PageResult<SysLog> listPage(SysLogPageQuery query);
}
