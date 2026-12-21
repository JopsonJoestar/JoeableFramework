package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "删除库区")
public class WareZoneDeleteParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "库区主键")
    private String wareZoneId;

    @NotNull
    @PositiveOrZero
    @Schema(description = "版本号")
    private Long version;
}
