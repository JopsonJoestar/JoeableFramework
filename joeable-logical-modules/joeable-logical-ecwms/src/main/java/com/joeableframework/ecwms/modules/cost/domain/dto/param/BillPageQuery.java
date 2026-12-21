package com.joeableframework.ecwms.modules.cost.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Schema(description = "费用对账查询")
public class BillPageQuery extends PageQuery {

    @Schema(description = "仓库主键")
    @Size(max = 32)
    private String warehouseId;

    @Schema(description = "合同主键")
    @Size(max = 32)
    private String costContractId;

    @Schema(description = "单号、合同编号或客户")
    @Size(max = 100)
    private String keyword;

    @Schema(description = "账期内的日期")
    private LocalDate date;

    @Schema(description = "对账状态码")
    private Integer costStatus;

    @Schema(description = "收支方向码")
    private Integer ieTag;

    @Schema(description = "费用单类型")
    @Size(max = 24)
    private String costType;
}
