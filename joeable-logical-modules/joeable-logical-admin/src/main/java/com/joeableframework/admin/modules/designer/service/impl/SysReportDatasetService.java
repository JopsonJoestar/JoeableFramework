package com.joeableframework.admin.modules.designer.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.designer.domain.entity.SysReportDataset;
import com.joeableframework.admin.modules.designer.mapper.SysReportDatasetMapper;
import com.joeableframework.admin.modules.designer.service.ISysReportDatasetService;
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
public class SysReportDatasetService extends CrudService<SysReportDatasetMapper, SysReportDataset> implements ISysReportDatasetService {
    @Override
    public List<SysReportDataset> listByOwners(Collection<String> ownerIds) {
        if (ownerIds.isEmpty()) return List.of();
        return list(Wrappers.<SysReportDataset>lambdaQuery().in(SysReportDataset::getSysReportId, ownerIds));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveSnapshot(Collection<String> ownerIds, List<SysReportDataset> records) {
        ReportChildRows.save(this, ownerIds, listByOwners(ownerIds), records,
                SysReportDataset::getSysReportDatasetId, SysReportDataset::getSysReportId);
    }
}
