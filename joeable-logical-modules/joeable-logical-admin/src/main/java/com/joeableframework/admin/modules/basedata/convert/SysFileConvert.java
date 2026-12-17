package com.joeableframework.admin.modules.basedata.convert;

import cn.hutool.core.lang.Dict;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysFileRow;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysFileUploadResult;
import com.joeableframework.admin.modules.basedata.domain.entity.SysFile;
import com.joeableframework.admin.modules.basedata.domain.entity.SysFilePart;
import com.joeableframework.admin.modules.rights.convert.AdminNameContext;
import com.joeableframework.admin.modules.rights.convert.AdminQualifier;
import com.joeableframework.admin.modules.rights.convert.qualifier.SysUserName;
import org.dromara.x.file.storage.core.FileInfo;
import org.dromara.x.file.storage.core.hash.HashInfo;
import org.dromara.x.file.storage.core.upload.FilePartInfo;
import org.mapstruct.Context;
import org.mapstruct.InheritInverseConfiguration;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Mapper(uses = AdminQualifier.class)
public interface SysFileConvert {

    @Mapping(target = "sysFileId", source = "id")
    @Mapping(target = "originalFileName", source = "originalFilename")
    @Mapping(target = "fileExt", source = "ext")
    @Mapping(target = "fileSize", source = "size")
    @Mapping(target = "hasThumbnail", expression = "java(info.getThFilename() != null)")
    SysFileUploadResult toUploadResult(FileInfo info);

    @Mapping(target = "hasThumbnail", expression = "java(record.getThFileName() != null)")
    @Mapping(target = "uploaderName", source = "createId", qualifiedBy = SysUserName.class)
    SysFileRow toRow(SysFile record, @Context AdminNameContext context);

    List<SysFileRow> toRows(List<SysFile> records, @Context AdminNameContext context);

    @Mapping(target = "sysFileId", source = "id")
    @Mapping(target = "fileUrl", source = "url")
    @Mapping(target = "filePath", source = "path")
    @Mapping(target = "fileName", source = "filename")
    @Mapping(target = "originalFileName", source = "originalFilename")
    @Mapping(target = "fileExt", source = "ext")
    @Mapping(target = "fileSize", source = "size")
    @Mapping(target = "thFileUrl", source = "thUrl")
    @Mapping(target = "thFileName", source = "thFilename")
    @Mapping(target = "thFileSize", source = "thSize")
    @Mapping(target = "fileAttr", source = "attr")
    @Mapping(target = "fileAcl", source = "fileAcl", qualifiedByName = "acl")
    @Mapping(target = "thFileAcl", source = "thFileAcl", qualifiedByName = "acl")
    @Mapping(target = "createId", ignore = true)
    @Mapping(target = "updateId", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    SysFile toEntity(FileInfo info, @Context JsonMapper json);

    @InheritInverseConfiguration(name = "toEntity")
    @Mapping(target = "fileAcl", expression = "java(entity.getFileAcl())")
    @Mapping(target = "thFileAcl", expression = "java(entity.getThFileAcl())")
    FileInfo toFileInfo(SysFile entity, @Context JsonMapper json);

    @Mapping(target = "sysFilePartId", ignore = true)
    @Mapping(target = "createId", ignore = true)
    @Mapping(target = "updateId", ignore = true)
    @Mapping(target = "updateTime", source = "lastModified")
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    void toEntity(FilePartInfo info, @MappingTarget SysFilePart part, @Context JsonMapper json);

    @Named("acl")
    default String acl(Object value) {
        return value == null ? null : value.toString();
    }

    default LocalDateTime toLocalTime(Date value) {
        return value == null ? null : LocalDateTime.ofInstant(value.toInstant(), ZoneId.systemDefault());
    }

    default Date toDate(LocalDateTime value) {
        return value == null ? null : Date.from(value.atZone(ZoneId.systemDefault()).toInstant());
    }

    default String toJson(Map<?, ?> values, @Context JsonMapper json) {
        return values == null ? null : json.writeValueAsString(values);
    }

    default Map<String, String> metadata(String value, @Context JsonMapper json) {
        return value == null ? null : json.readValue(value, new TypeReference<>() {});
    }

    default Dict attributes(String value, @Context JsonMapper json) {
        return value == null ? null : json.readValue(value, Dict.class);
    }

    default HashInfo hashes(String value, @Context JsonMapper json) {
        return value == null ? null : new HashInfo(metadata(value, json));
    }
}
