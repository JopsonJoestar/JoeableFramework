package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "币别资料")
public class CurrencyRow extends AuditResult {

    @Schema(description = "币别主键")
    private String currencyId;

    @Schema(description = "海关币别代码")
    private String currencyCode;

    @Schema(description = "币别中文名称")
    private String currencyName;

    @Schema(description = "币别英文名称")
    private String currencyNameEn;

    @Schema(description = "ISO三位字母代码")
    private String isoCode;

    @Schema(description = "ISO三位数字代码")
    private String isoNumeric;

    @Schema(description = "货币符号")
    private String currencySymbol;

    @Schema(description = "金额小数位数")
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
