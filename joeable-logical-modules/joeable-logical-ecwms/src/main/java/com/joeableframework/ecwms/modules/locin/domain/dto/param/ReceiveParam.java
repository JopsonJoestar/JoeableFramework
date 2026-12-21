package com.joeableframework.ecwms.modules.locin.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "一笔扫码收货")
public class ReceiveParam {

    @Schema(description = "入库作业主键")
    @NotBlank
    @Size(max = 32)
    private String locinJobId;

    @Schema(description = "作业版本")
    @NotNull
    private Long version;

    @Schema(description = "同一确认的重试标识")
    @NotBlank
    @Size(max = 80)
    private String eventKey;

    @Schema(description = "实际收货库位")
    @NotBlank
    @Size(max = 32)
    private String wareBinId;

    @Schema(description = "实收品质明细")
    @NotEmpty
    @Size(max = 1000)
    private List<@Valid @NotNull ReceiveItemParam> items;
}
