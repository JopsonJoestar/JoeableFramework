package com.joeableframework.ecwms.modules.locin.convert;

import com.joeableframework.ecwms.common.file.AttachmentFileAccess;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinAttachmentParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinAttachmentRow;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobAttachment;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface LocinJobAttachmentConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locinJobId", source = "locinJobId")
    @Mapping(target = "sysFileId", source = "param.sysFileId")
    @Mapping(target = "attachmentType", source = "param.attachmentType")
    @Mapping(target = "fileName", source = "file.fileName")
    @Mapping(target = "fileSize", source = "file.fileSize")
    @Mapping(target = "contentType", source = "file.contentType")
    LocinJobAttachment toEntity(String locinJobId, LocinAttachmentParam param, AttachmentFileAccess.Metadata file);

    LocinAttachmentRow toRow(LocinJobAttachment attachment);
}
