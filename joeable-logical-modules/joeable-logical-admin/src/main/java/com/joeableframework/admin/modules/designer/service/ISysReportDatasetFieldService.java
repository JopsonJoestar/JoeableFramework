package com.joeableframework.admin.modules.designer.service;

import com.joeableframework.admin.modules.designer.domain.entity.SysReportDatasetField;
import com.joeableframework.mybatisplus.service.ICrudService;
import java.util.Collection;
import java.util.List;

public interface ISysReportDatasetFieldService extends ICrudService<SysReportDatasetField> {
    List<SysReportDatasetField> listByOwners(Collection<String> ownerIds);
    void saveSnapshot(Collection<String> ownerIds, List<SysReportDatasetField> records);
}
