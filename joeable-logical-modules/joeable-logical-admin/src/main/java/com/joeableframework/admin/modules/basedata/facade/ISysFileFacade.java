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

    /** 仅供服务端已校验业务单据权限、通过真实关联解析文件主键后调用。 */
    void downloadReference(String sysFileId, HttpServletResponse response) throws IOException;

    /** 业务模块已校验归属、文件类型和大小后读取原始内容。 */
    byte[] readReference(com.joeableframework.admin.modules.basedata.domain.entity.SysFile file);

    R<Void> doDeleteById(String sysFileId);
}
