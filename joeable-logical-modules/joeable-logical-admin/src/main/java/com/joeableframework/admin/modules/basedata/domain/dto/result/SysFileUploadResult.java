package com.joeableframework.admin.modules.basedata.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "文件上传结果")
public class SysFileUploadResult {

    @Schema(description = "文件 ID，供业务表引用")
    private String sysFileId;

    @Schema(description = "原始文件名")
    private String originalFileName;

    @Schema(description = "扩展名")
    private String fileExt;

    @Schema(description = "文件大小，字节")
    private Long fileSize;

    @Schema(description = "原文件 MIME 类型")
    private String contentType;

    @Schema(description = "是否已生成缩略图")
    private Boolean hasThumbnail;
}
