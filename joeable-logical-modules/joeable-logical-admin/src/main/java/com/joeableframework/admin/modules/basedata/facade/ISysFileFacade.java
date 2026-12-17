package com.joeableframework.admin.modules.basedata.facade;

import com.joeableframework.admin.modules.basedata.domain.dto.param.SysFilePageQuery;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysFileRow;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysFileUploadResult;
import com.joeableframework.admin.modules.basedata.file.SysFileUploadOptions;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collection;

public interface ISysFileFacade {

    SysFileUploadResult doUpload(MultipartFile file);

    /** 新增关联时在业务保存事务内校验并锁定上传人的有效文件。 */
    void validateReferences(Collection<String> sysFileIds, SysFileUploadOptions options);

    void validateReference(String sysFileId, SysFileUploadOptions options);

    PageResult<SysFileRow> doPageGrid(SysFilePageQuery query);

    void doThumbnail(String sysFileId, HttpServletResponse response) throws IOException;

    void doPreview(String sysFileId, HttpServletResponse response) throws IOException;

    void doDownload(String sysFileId, HttpServletResponse response) throws IOException;

    R<Void> doDeleteById(String sysFileId);
}
