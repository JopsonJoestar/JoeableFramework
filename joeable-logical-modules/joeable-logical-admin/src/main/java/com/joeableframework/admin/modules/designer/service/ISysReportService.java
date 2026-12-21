package com.joeableframework.admin.modules.designer.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.admin.modules.designer.domain.dto.param.SysReportPageQuery;
import com.joeableframework.admin.modules.designer.domain.entity.SysReport;
import com.joeableframework.mybatisplus.service.ICrudService;
import java.util.Collection;
import java.util.List;

public interface ISysReportService extends ICrudService<SysReport> {
    PageResult<SysReport> listPage(SysReportPageQuery query);
    boolean existsCode(String code, String excludedId);
    List<SysReport> findByCode(String code);
    boolean updateAggregate(SysReport entity, long expectedVersion);
}
