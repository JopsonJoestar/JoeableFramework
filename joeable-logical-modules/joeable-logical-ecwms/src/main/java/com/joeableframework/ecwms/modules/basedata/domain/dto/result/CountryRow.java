package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "国别资料")
public class CountryRow extends AuditResult {

    @Schema(description = "国别主键")
    private String countryId;

    @Schema(description = "海关国别代码")
    private String countryCode;

    @Schema(description = "国别中文名称")
    private String countryName;

    @Schema(description = "国别英文名称")
    private String countryNameEn;

    @Schema(description = "ISO两位字母代码")
    private String isoAlpha2;

    @Schema(description = "ISO三位字母代码")
    private String isoAlpha3;

    @Schema(description = "ISO三位数字代码")
    private String isoNumeric;

    @Schema(description = "助记码")
    private String helpCode;

    @Schema(description = "排序号")
    private Integer sortNo;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "乐观锁版本号")
    private Long version;
}
