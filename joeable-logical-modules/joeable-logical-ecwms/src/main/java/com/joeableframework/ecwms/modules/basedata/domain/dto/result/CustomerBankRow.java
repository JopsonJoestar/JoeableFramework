package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "银行账户信息")
public class CustomerBankRow {

    @Schema(description = "银行账户主键")
    private String customerBankId;

    @Schema(description = "版本号")
    private Long version;

    @Schema(description = "银行中文名称")
    private String bankNameCn;

    @Schema(description = "银行英文名称")
    private String bankNameEn;

    @Schema(description = "银行账号")
    private String accountNo;

    @Schema(description = "账户中文名称")
    private String accountNameCn;

    @Schema(description = "账户英文名称")
    private String accountNameEn;

    @Schema(description = "币别代码")
    private String currencyCode;

    @Schema(description = "本币别默认账户")
    private Boolean defaulted;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "备注")
    private String remark;
}
