package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "可参与核算的合同版本")
public class CostContractOption {

    @Schema(description = "合同主键")
    private String costContractId;

    @Schema(description = "合同编号")
    private String contractNo;

    @Schema(description = "合同名称")
    private String contractName;

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "委托人主键")
    private String entrusterId;

    @Schema(description = "结算客户主键")
    private String costCustomerId;

    @Schema(description = "币别代码")
    private String currencyCode;

    @Schema(description = "收支方向")
    private CostDirectionEnum ieTag;

    @Schema(description = "合同版本号")
    private Integer revisionNo;

    @Schema(description = "仓库当地生效首日")
    private LocalDate effectiveStartTime;

    @Schema(description = "仓库当地截止日（不含）")
    private LocalDate effectiveEndTime;
}
