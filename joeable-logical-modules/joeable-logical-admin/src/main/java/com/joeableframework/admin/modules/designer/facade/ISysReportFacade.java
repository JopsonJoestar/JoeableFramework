package com.joeableframework.admin.modules.designer.facade;

import com.joeableframework.admin.modules.designer.domain.dto.*;
import com.joeableframework.admin.modules.designer.domain.dto.param.SysReportPageQuery;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportCommands;
import com.joeableframework.admin.modules.designer.domain.dto.record.SysReportRow;
import com.joeableframework.admin.modules.designer.domain.model.*;
import com.joeableframework.core.domain.page.PageResult;

public interface ISysReportFacade {
    PageResult<SysReportRow> doPageGrid(SysReportPageQuery query);
    ReportDefinition doGetById(String sysReportId);
    ReportDefinition doSave(ReportDefinition definition);
    void doDelete(ReportCommands.Delete command);
    void doSetState(ReportCommands.State command);
}
