package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import com.joeableframework.ecwms.common.enums.CostRateCodeEnum;
import com.joeableframework.ecwms.common.enums.JobModeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "合同费率明细")
public class CostContractRateRow {

    @Schema(description = "费率主键")
    private String costRateId;

    @Schema(description = "匹配优先级")
    private Integer ratePriority;

    @Schema(description = "商品计费分类")
    private String skuCostType;

    @Schema(description = "保税属性")
    private Boolean bonded;

    @Schema(description = "作业方式")
    private JobModeEnum jobMode;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "费率编号")
    private String rateNo;

    @Schema(description = "费率名称")
    private String rateName;

    @Schema(description = "收费项目")
    private CostRateCodeEnum costRateCode;
}
