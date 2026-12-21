package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "包装数据")
public class PackRow extends AuditResult {

    @Schema(description = "包装主键")
    private String packId;

    @Schema(description = "包装名称")
    private String packName;

    @Schema(description = "主单位")
    private String mainUnit;

    @Schema(description = "每内包装折合主单位数量")
    private BigDecimal innerQty;

    @Schema(description = "内包装单位")
    private String innerUnit;

    @Schema(description = "每外包装折合主单位数量")
    private BigDecimal outerQty;

    @Schema(description = "外包装单位")
    private String outerUnit;

    @Schema(description = "每托盘折合主单位数量")
    private BigDecimal palletQty;

    @Schema(description = "托盘单位")
    private String palletUnit;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "乐观锁版本号")
    private Long version;
}
