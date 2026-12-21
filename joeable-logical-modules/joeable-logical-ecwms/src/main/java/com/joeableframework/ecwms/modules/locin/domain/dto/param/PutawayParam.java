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
@Schema(description = "实际上架")
public class PutawayParam {

    @Schema(description = "作业主键")
    @NotBlank
    @Size(max = 32)
    private String locinJobId;

    @Schema(description = "作业版本")
    @NotNull
    private Long version;

    @Schema(description = "业务执行键，重试不变")
    @NotBlank
    @Size(max = 80)
    private String eventKey;

    @Schema(description = "上架明细")
    @NotEmpty
    @Size(max = 1000)
    private List<@NotNull @Valid PutawayLine> items;
}
