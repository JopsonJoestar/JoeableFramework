package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "出库作业审核或撤审")
public class LocoutJobAuditParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "出库作业单主键")
    private String locoutJobId;

    @NotNull
    @Schema(description = "乐观锁版本号")
    private Long version;

    @NotNull
    @Schema(description = "是否审核")
    private Boolean audit;
}
