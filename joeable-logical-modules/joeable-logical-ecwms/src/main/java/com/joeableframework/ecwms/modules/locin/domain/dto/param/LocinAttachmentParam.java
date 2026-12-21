package com.joeableframework.ecwms.modules.locin.domain.dto.param;

import com.joeableframework.ecwms.common.enums.LocinAttachmentEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "作业附件关联")
public class LocinAttachmentParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "系统文件主键")
    private String sysFileId;

    @NotNull
    @Schema(description = "附件分类代码")
    private LocinAttachmentEnum attachmentType;
}
