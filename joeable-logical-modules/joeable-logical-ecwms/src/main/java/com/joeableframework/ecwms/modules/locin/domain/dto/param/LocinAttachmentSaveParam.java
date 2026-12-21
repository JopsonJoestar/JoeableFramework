package com.joeableframework.ecwms.modules.locin.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "保存作业附件")
public class LocinAttachmentSaveParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "入库作业单主键")
    private String locinJobId;

    @NotNull
    @Schema(description = "乐观锁版本号")
    private Long version;

    @NotNull
    @Size(max = 100)
    @Schema(description = "本次保留的全部附件")
    private List<@Valid @NotNull LocinAttachmentParam> attachments;
}
