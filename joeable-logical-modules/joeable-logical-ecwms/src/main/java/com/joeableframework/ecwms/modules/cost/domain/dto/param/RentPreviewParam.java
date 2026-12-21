package com.joeableframework.ecwms.modules.cost.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Schema(description = "仓租试算与重算范围")
public class RentPreviewParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "合同主键")
    private String costContractId;

    @NotNull
    @Schema(description = "账期内任意日期")
    private LocalDate date;
}
