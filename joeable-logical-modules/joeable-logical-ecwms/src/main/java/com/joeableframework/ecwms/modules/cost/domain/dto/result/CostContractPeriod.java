package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "合同账期，按仓库自然日计算")
public class CostContractPeriod {

    @Schema(description = "起始日")
    private LocalDate start;

    @Schema(description = "截止日（不含）")
    private LocalDate end;

    @Schema(description = "账期已结束")
    private Boolean closed;
}
