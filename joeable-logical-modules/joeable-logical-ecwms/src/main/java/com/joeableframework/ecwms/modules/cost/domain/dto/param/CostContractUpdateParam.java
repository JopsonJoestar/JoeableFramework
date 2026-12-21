package com.joeableframework.ecwms.modules.cost.domain.dto.param;

import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.RentMethodEnum;
import com.joeableframework.ecwms.common.enums.RentStartEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "修改合同")
public class CostContractUpdateParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "合同主键")
    private String costContractId;

    @NotNull
    @PositiveOrZero
    @Schema(description = "乐观锁版本")
    private Long version;

    @NotBlank
    @Size(max = 60)
    @Schema(description = "合同编号")
    private String contractNo;

    @NotBlank
    @Size(max = 150)
    @Schema(description = "合同名称")
    private String contractName;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @NotBlank
    @Size(max = 3)
    @Schema(description = "币别代码")
    private String currencyCode;

    @NotNull
    @Schema(description = "收支方向")
    private CostDirectionEnum ieTag;

    @NotNull
    @Schema(description = "仓库当地生效首日")
    private LocalDate effectiveStartTime;

    @Schema(description = "仓库当地截止日（不含）")
    private LocalDate effectiveEndTime;

    @NotNull
    @Schema(description = "是否启用")
    private Boolean enabled;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "委托人主键")
    private String entrusterId;

    @Size(max = 32)
    @Schema(description = "货主主键")
    private String shipperId;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "结算客户主键")
    private String costCustomerId;

    @Pattern(regexp = "CARRIER|LOADER|FORKLIFT|CRANE|TALLY")
    @Schema(description = "支出服务角色")
    private String serviceRole;

    @NotNull
    @Min(1)
    @Max(31)
    @Schema(description = "每月账期起始日")
    private Integer settlementDay;

    @NotNull
    @PositiveOrZero
    @Schema(description = "免租天数")
    private Integer freeDays;

    @NotNull
    @Schema(description = "仓租日计量方式")
    private RentMethodEnum rentMethod;

    @NotNull
    @Schema(description = "免租起算方式")
    private RentStartEnum rentStart;

    @NotNull
    @Schema(description = "合同明细")
    private List<@NotNull @Valid CostContractRateParam> rates;
}
