package com.joeableframework.admin.modules.designer.service.impl;

import cn.hutool.core.util.StrUtil;
import com.joeableframework.core.domain.page.PageResult;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.basedata.service.SysFileReference;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.admin.modules.designer.domain.dto.param.SysReportPageQuery;
import com.joeableframework.admin.modules.designer.domain.entity.SysReport;
import com.joeableframework.admin.modules.designer.mapper.SysReportMapper;
import com.joeableframework.admin.modules.designer.service.ISysReportService;
import com.joeableframework.mybatisplus.service.CrudService;
import com.joeableframework.security.util.SecurityUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true, rollbackFor = Exception.class)
public class SysReportService extends CrudService<SysReportMapper, SysReport> implements ISysReportService, SysFileReference {
    @Override
    public boolean isReferenced(String sysFileId) {
        return exists(Wrappers.<SysReport>lambdaQuery().eq(SysReport::getThumbnailFileId, sysFileId));
    }

    @Override
    public PageResult<SysReport> listPage(SysReportPageQuery query) {
        return listPage(query, Wrappers.<SysReport>lambdaQuery()
                .like(StrUtil.isNotBlank(query.getReportCode()), SysReport::getReportCode, query.getReportCode())
                .like(StrUtil.isNotBlank(query.getReportName()), SysReport::getReportName, query.getReportName())
                .eq(query.getDisabled() != null, SysReport::isDisabled, query.getDisabled())
                .ge(query.getCreateTimeBegin() != null, SysReport::getCreateTime, query.getCreateTimeBegin())
                .lt(query.getCreateTimeEnd() != null, SysReport::getCreateTime, query.getCreateTimeEnd() == null ? null : query.getCreateTimeEnd().plusSeconds(1))
                .orderByDesc(SysReport::getCreateTime, SysReport::getSysReportId));
    }

    @Override
    public boolean existsCode(String code, String excludedId) {
        return count(Wrappers.<SysReport>lambdaQuery().eq(SysReport::getReportCode, code)
                .ne(StrUtil.isNotBlank(excludedId), SysReport::getSysReportId, excludedId)) > 0;
    }

    @Override
    public List<SysReport> findByCode(String code) {
        return list(Wrappers.<SysReport>lambdaQuery().eq(SysReport::getReportCode, code).last("LIMIT 2"));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateAggregate(SysReport entity, long expectedVersion) {
        entity.setVersion(expectedVersion);
        return updateById(entity);
    }
}
