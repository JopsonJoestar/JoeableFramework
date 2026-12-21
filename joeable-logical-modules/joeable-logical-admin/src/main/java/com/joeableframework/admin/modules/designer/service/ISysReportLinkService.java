package com.joeableframework.admin.modules.designer.service;

import com.joeableframework.admin.modules.designer.domain.entity.SysReportLink;
import com.joeableframework.mybatisplus.service.ICrudService;
import java.util.Collection;
import java.util.List;

public interface ISysReportLinkService extends ICrudService<SysReportLink> {
    List<SysReportLink> listByOwners(Collection<String> ownerIds);
    List<SysReportLink> listDrillLinks();
    void saveSnapshot(Collection<String> ownerIds, List<SysReportLink> records);
}
