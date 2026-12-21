package com.joeableframework.ecwms.modules.locin.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "按原事件冲销整次收货")
public class CancelReceiptParam {

    @Schema(description = "入库作业主键")
    @NotBlank
    @Size(max = 32)
    private String locinJobId;

    @Schema(description = "作业版本")
    @NotNull
    private Long version;

    @Schema(description = "原收货事件主键")
    @NotBlank
    @Size(max = 32)
    private String stockEventId;
}
