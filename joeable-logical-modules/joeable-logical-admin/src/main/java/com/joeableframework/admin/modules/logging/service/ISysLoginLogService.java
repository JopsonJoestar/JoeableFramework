package com.joeableframework.admin.modules.logging.service;

import com.joeableframework.admin.modules.logging.domain.dto.param.SysLoginLogPageQuery;
import com.joeableframework.admin.modules.logging.domain.entity.SysLoginLog;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.mybatisplus.service.ICrudService;

public interface ISysLoginLogService extends ICrudService<SysLoginLog> {

    PageResult<SysLoginLog> listPage(SysLoginLogPageQuery query);
}
