package com.joeableframework.admin.modules.basedata.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysFilePageQuery;
import com.joeableframework.admin.modules.basedata.domain.entity.SysFile;
import com.joeableframework.admin.modules.basedata.mapper.SysFileMapper;
import com.joeableframework.admin.modules.basedata.service.ISysFileService;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.mybatisplus.service.CrudService;
import com.joeableframework.security.constant.SecurityConstant;
import com.joeableframework.security.util.SecurityUtil;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Service
public class SysFileService extends CrudService<SysFileMapper, SysFile> implements ISysFileService {

    @Override
    public PageResult<SysFile> listPage(SysFilePageQuery query) {
        var filter = manageableFiles()
                .select(SysFile::getSysFileId, SysFile::getOriginalFileName, SysFile::getFileExt, SysFile::getFileSize,
                        SysFile::getThFileName, SysFile::getObjectType, SysFile::getObjectId,
                        SysFile::getCreateId, SysFile::getCreateTime)
                .like(StrUtil.isNotEmpty(query.getOriginalFileName()), SysFile::getOriginalFileName, query.getOriginalFileName())
                .eq(StrUtil.isNotEmpty(query.getFileExt()), SysFile::getFileExt, query.getFileExt())
                .eq(StrUtil.isNotEmpty(query.getObjectType()), SysFile::getObjectType, query.getObjectType())
                .eq(StrUtil.isNotEmpty(query.getObjectId()), SysFile::getObjectId, query.getObjectId())
                .orderByDesc(SysFile::getCreateTime, SysFile::getSysFileId);
        if (query.getStartDate() != null) {
            filter.ge(SysFile::getCreateTime, query.getStartDate().atStartOfDay());
        }
        if (query.getEndDate() != null) {
            filter.lt(SysFile::getCreateTime, query.getEndDate().plusDays(1).atStartOfDay());
        }
        return listPage(query, filter);
    }

    @Override
    public List<SysFile> listReferencesForUpdate(Collection<String> sysFileIds) {
        return list(Wrappers.<SysFile>lambdaQuery()
                .select(SysFile::getSysFileId, SysFile::getFileExt, SysFile::getFileSize,
                        SysFile::getUploadId, SysFile::getUploadStatus)
                .eq(SysFile::getCreateId, SecurityUtil.requireLoginUser().getSysUserId())
                .in(SysFile::getSysFileId, sysFileIds)
                .orderByAsc(SysFile::getSysFileId).last("FOR UPDATE"));
    }

    @Override
    public Optional<SysFile> getManageableFile(String sysFileId, boolean forUpdate) {
        return getOneOpt(manageableFiles().eq(SysFile::getSysFileId, sysFileId)
                .last(forUpdate, "FOR UPDATE"));
    }

    @Override
    public boolean existsByUrlForUpdate(String url) {
        return getOneOpt(Wrappers.<SysFile>lambdaQuery().select(SysFile::getSysFileId)
                .eq(SysFile::getFileUrl, url).last("FOR UPDATE")).isPresent();
    }

    @Override
    public Optional<SysFile> getByUrl(String url, boolean forUpdate) {
        return getOneOpt(Wrappers.<SysFile>lambdaQuery()
                .eq(SysFile::getFileUrl, url).last(forUpdate, "FOR UPDATE"));
    }

    @Override
    public boolean existsUploadIdIncludingDeleted(String uploadId) {
        return getBaseMapper().existsUploadIdIncludingDeleted(uploadId);
    }

    @Override
    public Optional<SysFile> getUploadForUpdate(String uploadId) {
        return getOneOpt(Wrappers.<SysFile>lambdaQuery()
                .eq(SysFile::getUploadId, uploadId).last("FOR UPDATE"));
    }

    private static LambdaQueryWrapper<SysFile> manageableFiles() {
        var loginUser = SecurityUtil.requireLoginUser();
        boolean admin = SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode());
        return Wrappers.<SysFile>lambdaQuery()
                .eq(!admin, SysFile::getCreateId, loginUser.getSysUserId())
                .and(q -> q.isNull(SysFile::getUploadId).isNull(SysFile::getUploadStatus)
                        .or().eq(SysFile::getUploadStatus, 2));
    }
}
