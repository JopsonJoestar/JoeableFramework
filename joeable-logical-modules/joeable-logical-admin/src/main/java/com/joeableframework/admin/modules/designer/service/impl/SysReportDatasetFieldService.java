package com.joeableframework.admin.modules.designer.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.designer.domain.entity.SysReportDatasetField;
import com.joeableframework.admin.modules.designer.mapper.SysReportDatasetFieldMapper;
import com.joeableframework.admin.modules.designer.service.ISysReportDatasetFieldService;
import com.joeableframework.admin.modules.designer.service.support.SysReportDetailSynchronizer;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

@Service
@Transactional(readOnly = true, rollbackFor = Exception.class)
public class SysReportDatasetFieldService extends CrudService<SysReportDatasetFieldMapper, SysReportDatasetField> implements ISysReportDatasetFieldService {
    @Override
    public List<SysReportDatasetField> listByOwners(Collection<String> ownerIds) {
        if (ownerIds.isEmpty()) return List.of();
        return list(Wrappers.<SysReportDatasetField>lambdaQuery().in(SysReportDatasetField::getSysReportDatasetId, ownerIds));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveSnapshot(Collection<String> ownerIds, List<SysReportDatasetField> records) {
        SysReportDetailSynchronizer.synchronize(this, ownerIds, listByOwners(ownerIds), records,
                SysReportDatasetField::getSysReportDatasetFieldId, SysReportDatasetField::getSysReportDatasetId);
    }
}
