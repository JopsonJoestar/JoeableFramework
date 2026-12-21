package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import com.joeableframework.ecwms.common.enums.CostBasisEnum;
import com.joeableframework.ecwms.common.enums.CostRateCodeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "审核启用的费率")
public class CostRateOption {

    @Schema(description = "费率主键")
    private String costRateId;

    @Schema(description = "费率编号")
    private String rateNo;

    @Schema(description = "费率名称")
    private String rateName;

    @Schema(description = "仓库当地生效首日")
    private LocalDate effectiveStartTime;

    @Schema(description = "仓库当地截止日（不含）")
    private LocalDate effectiveEndTime;

    @Schema(description = "收费项目")
    private CostRateCodeEnum costRateCode;

    @Schema(description = "计费依据")
    private CostBasisEnum costBasis;
}
