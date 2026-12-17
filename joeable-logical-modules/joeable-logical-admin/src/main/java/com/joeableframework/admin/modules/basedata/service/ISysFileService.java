package com.joeableframework.admin.modules.basedata.service;

import com.joeableframework.admin.modules.basedata.domain.dto.param.SysFilePageQuery;
import com.joeableframework.admin.modules.basedata.domain.entity.SysFile;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ISysFileService extends ICrudService<SysFile> {

    PageResult<SysFile> listPage(SysFilePageQuery query);

    List<SysFile> listReferencesForUpdate(Collection<String> sysFileIds);

    Optional<SysFile> getManageableFile(String sysFileId, boolean forUpdate);

    boolean existsByUrlForUpdate(String url);

    Optional<SysFile> getByUrl(String url, boolean forUpdate);

    boolean existsUploadIdIncludingDeleted(String uploadId);

    Optional<SysFile> getUploadForUpdate(String uploadId);
}
