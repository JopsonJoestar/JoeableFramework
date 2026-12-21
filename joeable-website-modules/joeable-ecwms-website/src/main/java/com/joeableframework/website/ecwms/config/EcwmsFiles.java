package com.joeableframework.website.ecwms.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.basedata.domain.entity.SysFile;
import com.joeableframework.admin.modules.basedata.facade.ISysFileFacade;
import com.joeableframework.admin.modules.basedata.file.SysFileUploadOptions;
import com.joeableframework.admin.modules.basedata.service.ISysFileService;
import com.joeableframework.admin.modules.basedata.service.SysFileReference;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobAttachment;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobAttachmentService;
import com.joeableframework.ecwms.modules.locin.service.LocinFiles;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class EcwmsFiles implements LocinFiles {

    private final ISysFileFacade sysFileFacade;
    private final ISysFileService sysFileService;

    public EcwmsFiles(ISysFileFacade sysFileFacade, ISysFileService sysFileService) {
        this.sysFileFacade = sysFileFacade;
        this.sysFileService = sysFileService;
    }

    @Bean
    static SysFileReference inboundAttachmentReference(ILocinJobAttachmentService service) {
        return id -> service.exists(Wrappers.<LocinJobAttachment>lambdaQuery().eq(LocinJobAttachment::getSysFileId, id));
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
