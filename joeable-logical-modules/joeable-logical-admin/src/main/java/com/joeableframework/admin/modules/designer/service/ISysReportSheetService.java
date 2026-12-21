package com.joeableframework.admin.modules.designer.service;

import com.joeableframework.admin.modules.designer.domain.entity.SysReportSheet;
import com.joeableframework.mybatisplus.service.ICrudService;
import java.util.Collection;
import java.util.List;

public interface ISysReportSheetService extends ICrudService<SysReportSheet> {
    List<SysReportSheet> listByOwners(Collection<String> ownerIds);
    void saveSnapshot(Collection<String> ownerIds, List<SysReportSheet> records);
}
