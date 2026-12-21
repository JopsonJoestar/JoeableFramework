package com.joeableframework.ecwms.modules.pda.domain.dto.result;

import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "手持端入库作业进度")
public class PdaJob {

    @Schema(description = "作业主键")
    private String locinJobId;

    @Schema(description = "作业单号")
    private String locinJobNo;

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "委托人名称")
    private String entrusterName;

    @Schema(description = "作业状态")
    private LocinStatusEnum locinStatus;

    @Schema(description = "作业版本")
    private Long version;

    @Schema(description = "同单位任务数量")
    private BigDecimal taskQty;

    @Schema(description = "同单位实收数量")
    private BigDecimal actQty;

    @Schema(description = "同单位上架数量")
    private BigDecimal putQty;

    @Schema(description = "数量单位")
    private String qtyUnit;
}
