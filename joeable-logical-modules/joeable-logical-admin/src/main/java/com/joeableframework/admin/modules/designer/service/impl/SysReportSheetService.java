package com.joeableframework.admin.modules.designer.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.basedata.service.SysFileReference;
import com.joeableframework.admin.modules.designer.domain.entity.SysReportSheet;
import com.joeableframework.admin.modules.designer.mapper.SysReportSheetMapper;
import com.joeableframework.admin.modules.designer.service.ISysReportSheetService;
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
public class SysReportSheetService extends CrudService<SysReportSheetMapper, SysReportSheet> implements ISysReportSheetService, SysFileReference {
    @Override
    public boolean isReferenced(String sysFileId) {
        return exists(Wrappers.<SysReportSheet>lambdaQuery().apply(
                "JSON_SEARCH(design_json, 'one', {0}, NULL, '$.print.backgroundFileId', '$.layers[*].fileId') IS NOT NULL", sysFileId));
    }

    @Override
    public List<SysReportSheet> listByOwners(Collection<String> ownerIds) {
        if (ownerIds.isEmpty()) return List.of();
        return list(Wrappers.<SysReportSheet>lambdaQuery().in(SysReportSheet::getSysReportId, ownerIds));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveSnapshot(Collection<String> ownerIds, List<SysReportSheet> records) {
        ReportChildRows.save(this, ownerIds, listByOwners(ownerIds), records,
                SysReportSheet::getSysReportSheetId, SysReportSheet::getSysReportId);
    }
}
