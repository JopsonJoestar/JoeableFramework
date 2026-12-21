package com.joeableframework.admin.modules.designer.service;

import com.joeableframework.admin.modules.designer.domain.entity.SysReportDatasetParam;
import com.joeableframework.mybatisplus.service.ICrudService;
import java.util.Collection;
import java.util.List;

public interface ISysReportDatasetParamService extends ICrudService<SysReportDatasetParam> {
    List<SysReportDatasetParam> listByOwners(Collection<String> ownerIds);
    void saveSnapshot(Collection<String> ownerIds, List<SysReportDatasetParam> records);
}
