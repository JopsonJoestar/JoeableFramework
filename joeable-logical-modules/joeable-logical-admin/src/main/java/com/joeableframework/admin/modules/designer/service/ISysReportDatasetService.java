package com.joeableframework.admin.modules.designer.service;

import com.joeableframework.admin.modules.designer.domain.entity.SysReportDataset;
import com.joeableframework.mybatisplus.service.ICrudService;
import java.util.Collection;
import java.util.List;

public interface ISysReportDatasetService extends ICrudService<SysReportDataset> {
    List<SysReportDataset> listByOwners(Collection<String> ownerIds);
    void saveSnapshot(Collection<String> ownerIds, List<SysReportDataset> records);
}
