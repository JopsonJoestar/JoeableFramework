package com.joeableframework.ecwms.modules.cost.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "合同分页条件")
public class CostContractPageQuery extends PageQuery {

    @Size(max = 150)
    @Schema(description = "合同编号或名称")
    private String keyword;

    @Size(max = 32)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @Size(max = 3)
    @Schema(description = "币别代码")
    private String currencyCode;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "是否已审核")
    private Boolean audited;

    @Size(max = 32)
    @Schema(description = "委托人主键")
    private String entrusterId;

    @Size(max = 32)
    @Schema(description = "结算客户主键")
    private String costCustomerId;

    @Min(-1)
    @Max(1)
    @Schema(description = "收支方向")
    private Integer ieTag;
}
