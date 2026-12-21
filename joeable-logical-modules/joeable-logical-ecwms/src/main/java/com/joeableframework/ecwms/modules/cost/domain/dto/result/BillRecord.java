package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import com.joeableframework.ecwms.common.enums.CostStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "对账过程")
public class BillRecord {

    @Schema(description = "处理后状态")
    private CostStatusEnum status;

    @Schema(description = "处理人")
    private String operatorId;

    @Schema(description = "处理时间")
    private LocalDateTime time;

    @Schema(description = "联系人")
    private String contactName;

    @Schema(description = "客户确认日期")
    private LocalDate confirmDate;

    @Schema(description = "意见或处理说明")
    private String remark;
}
