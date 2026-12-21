package com.joeableframework.ecwms.modules.cost.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@Schema(description = "按合同批量试算")
public class CalculatePreviewParam {

    @Schema(description = "仓库主键")
    @NotBlank @Size(max = 32)
    private String warehouseId;

    @Schema(description = "账期内的日期")
    @NotNull
    private LocalDate date;

    @Schema(description = "合同版本主键")
    @NotEmpty @Size(max = 100)
    private List<@NotBlank @Size(max = 32) String> costContractIds;
}
