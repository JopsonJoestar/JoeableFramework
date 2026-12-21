package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "计量单位资料")
public class UnitRow extends AuditResult {

    @Schema(description = "计量单位主键")
    private String unitId;

    @Schema(description = "海关计量单位代码")
    private String unitCode;

    @Schema(description = "单位中文名称")
    private String unitName;

    @Schema(description = "单位英文名称")
    private String unitNameEn;

    @Schema(description = "单位符号")
    private String unitSymbol;

    @Schema(description = "单位类型")
    private UnitTypeEnum unitType;

    @Schema(description = "基准计量单位主键")
    private String baseUnitId;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "每单位折合的基准量")
    private BigDecimal conversionRate;

    @Schema(description = "数量小数位数")
    private Integer decimalPlaces;

    @Schema(description = "排序号")
    private Integer sortNo;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "乐观锁版本号")
    private Long version;
}
