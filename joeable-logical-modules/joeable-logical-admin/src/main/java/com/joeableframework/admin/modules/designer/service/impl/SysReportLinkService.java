package com.joeableframework.admin.modules.designer.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.designer.domain.entity.SysReportLink;
import com.joeableframework.admin.modules.designer.mapper.SysReportLinkMapper;
import com.joeableframework.admin.modules.designer.service.ISysReportLinkService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true, rollbackFor = Exception.class)
public class SysReportLinkService extends CrudService<SysReportLinkMapper, SysReportLink> implements ISysReportLinkService {
    @Override
    public List<SysReportLink> listByOwners(Collection<String> ownerIds) {
        if (ownerIds.isEmpty()) return List.of();
        return list(Wrappers.<SysReportLink>lambdaQuery().in(SysReportLink::getSysReportId, ownerIds));
    }

    @Override
    public List<SysReportLink> listDrillLinks() {
        return list(Wrappers.<SysReportLink>lambdaQuery().eq(SysReportLink::getLinkType, "REPORT_DRILL"));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveSnapshot(Collection<String> ownerIds, List<SysReportLink> records) {
        ReportChildRows.save(this, ownerIds, listByOwners(ownerIds), records,
                SysReportLink::getSysReportLinkId, SysReportLink::getSysReportId);
    }
}
