package com.joeableframework.ecwms.modules.locout.convert;

import com.joeableframework.ecwms.common.file.AttachmentFileAccess;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutAttachmentParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutAttachmentRow;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobAttachment;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface LocoutJobAttachmentConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locoutJobId", source = "locoutJobId")
    @Mapping(target = "sysFileId", source = "param.sysFileId")
    @Mapping(target = "attachmentType", source = "param.attachmentType")
    @Mapping(target = "fileName", source = "file.fileName")
    @Mapping(target = "fileSize", source = "file.fileSize")
    @Mapping(target = "contentType", source = "file.contentType")
    LocoutJobAttachment toEntity(String locoutJobId, LocoutAttachmentParam param, AttachmentFileAccess.Metadata file);

    LocoutAttachmentRow toRow(LocoutJobAttachment attachment);
}
