package com.joeableframework.ecwms.modules.locin.domain.dto.result;

import com.joeableframework.ecwms.common.enums.LocinAttachmentEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "作业附件快照")
public class LocinAttachmentRow {

    @Schema(description = "入库作业附件主键")
    private String locinJobAttachmentId;

    @Schema(description = "入库作业单主键")
    private String locinJobId;

    @Schema(description = "附件分类代码")
    private LocinAttachmentEnum attachmentType;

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
