package com.joeableframework.ecwms.modules.locout.domain.dto.result;

import com.joeableframework.ecwms.common.enums.LocoutAttachmentEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "作业附件快照")
public class LocoutAttachmentRow {

    @Schema(description = "出库作业附件主键")
    private String locoutJobAttachmentId;

    @Schema(description = "出库作业单主键")
    private String locoutJobId;

    @Schema(description = "附件分类代码")
    private LocoutAttachmentEnum attachmentType;

    @Schema(description = "系统文件主键")
    private String sysFileId;

    @Schema(description = "文件名快照")
    private String fileName;

    @Schema(description = "MIME类型")
    private String contentType;

    @Schema(description = "文件大小")
    private Long fileSize;

    @Schema(description = "乐观锁版本号")
    private Long version;
}
