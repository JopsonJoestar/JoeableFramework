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
@Schema(description = "单份合同的出单请求")
public class CalculateContractParam {

    @Schema(description = "合同版本主键")
    @NotBlank @Size(max = 32)
    private String costContractId;

    @Schema(description = "账期内的日期")
    @NotNull
    private LocalDate date;

    @Schema(description = "业务执行标识")
    @NotBlank @Size(max = 80)
    private String eventKey;

    @Schema(description = "试算时的依据摘要")
    @NotBlank @Size(max = 128)
    private String fingerprint;
}
