package com.joeableframework.website.ecwms.config;

import com.joeableframework.admin.modules.basedata.file.SysFileReference;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobAttachmentService;
import org.springframework.stereotype.Component;

@Component
public class LocinJobAttachmentReference implements SysFileReference {

    private final ILocinJobAttachmentService attachmentService;

    public LocinJobAttachmentReference(ILocinJobAttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @Override
    public boolean isReferenced(String sysFileId) {
        return attachmentService.existsBySysFileId(sysFileId);
    }
}
