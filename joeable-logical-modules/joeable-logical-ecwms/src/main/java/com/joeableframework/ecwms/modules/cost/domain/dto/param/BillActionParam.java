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
@Schema(description = "费用审核、对账及作废")
public class BillActionParam {

    @Schema(description = "仓库主键")
    @NotBlank @Size(max = 32)
    private String warehouseId;

    @Schema(description = "费用单主键")
    @NotBlank @Size(max = 32)
    private String costId;

    @Schema(description = "乐观锁版本")
    @NotNull
    private Long version;

    @Schema(description = "联系人")
    @Size(max = 100)
    private String contactName;

    @Schema(description = "客户确认日期")
    private LocalDate confirmDate;

    @Schema(description = "意见或处理结果")
    @Size(max = 500)
    private String remark;
}
