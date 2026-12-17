package com.joeableframework.admin.modules.basedata.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "系统文件列表")
public class SysFileRow {

    @Schema(description = "文件 ID")
    private String sysFileId;

    @Schema(description = "原始文件名")
    private String originalFileName;

    @Schema(description = "扩展名")
    private String fileExt;

    @Schema(description = "文件大小，字节")
    private Long fileSize;

    @Schema(description = "是否有缩略图")
    private Boolean hasThumbnail;

    @Schema(description = "所属业务对象类型")
    private String objectType;

    @Schema(description = "所属业务对象标识")
    private String objectId;

    @Schema(description = "上传人姓名")
    private String uploaderName;

    @Schema(description = "上传时间")
    private LocalDateTime createTime;
}
