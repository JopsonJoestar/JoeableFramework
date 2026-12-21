package com.joeableframework.website.ecwms.config;

import com.joeableframework.admin.modules.basedata.domain.entity.SysFile;
import com.joeableframework.admin.modules.basedata.facade.ISysFileFacade;
import com.joeableframework.admin.modules.basedata.file.SysFileUploadOptions;
import com.joeableframework.admin.modules.basedata.service.ISysFileService;
import com.joeableframework.ecwms.common.file.AttachmentFileAccess;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class AdminFileAccessAdapter implements AttachmentFileAccess {

    private final ISysFileFacade sysFileFacade;
    private final ISysFileService sysFileService;

    public AdminFileAccessAdapter(ISysFileFacade sysFileFacade, ISysFileService sysFileService) {
        this.sysFileFacade = sysFileFacade;
        this.sysFileService = sysFileService;
    }

    @Override
    public Map<String, Metadata> lockUploads(Collection<String> ids) {
        sysFileFacade.validateReferences(ids, SysFileUploadOptions.DEFAULT);
        return sysFileService.listByIds(ids).stream().collect(Collectors.toMap(SysFile::getSysFileId,
                file -> new Metadata(file.getOriginalFileName(), file.getContentType(), file.getFileSize())));
    }

    @Override
    public void download(String sysFileId, HttpServletResponse response) throws IOException {
        sysFileFacade.downloadReference(sysFileId, response);
    }
}
