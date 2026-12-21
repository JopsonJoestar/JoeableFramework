package com.joeableframework.admin.modules.designer.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.designer.domain.entity.SysReportDatasetParam;
import com.joeableframework.admin.modules.designer.mapper.SysReportDatasetParamMapper;
import com.joeableframework.admin.modules.designer.service.ISysReportDatasetParamService;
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
public class SysReportDatasetParamService extends CrudService<SysReportDatasetParamMapper, SysReportDatasetParam> implements ISysReportDatasetParamService {
    @Override
    public List<SysReportDatasetParam> listByOwners(Collection<String> ownerIds) {
        if (ownerIds.isEmpty()) return List.of();
        return list(Wrappers.<SysReportDatasetParam>lambdaQuery().in(SysReportDatasetParam::getSysReportDatasetId, ownerIds));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveSnapshot(Collection<String> ownerIds, List<SysReportDatasetParam> records) {
        ReportChildRows.save(this, ownerIds, listByOwners(ownerIds), records,
                SysReportDatasetParam::getSysReportDatasetParamId, SysReportDatasetParam::getSysReportDatasetId);
    }
}
