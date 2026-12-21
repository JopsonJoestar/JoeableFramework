package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "银行账户明细")
public class CustomerBankParam {

    @Size(max = 32)
    @Schema(description = "银行账户主键")
    private String customerBankId;

    @PositiveOrZero
    @Schema(description = "版本号")
    private Long version;

    @Size(max = 100)
    @Schema(description = "银行中文名称")
    private String bankNameCn;

    @Size(max = 100)
    @Schema(description = "银行英文名称")
    private String bankNameEn;

    @Size(max = 100)
    @Schema(description = "银行账号，编辑时省略保留原值")
    private String accountNo;

    @Size(max = 255)
    @Schema(description = "账户中文名称")
    private String accountNameCn;

    @Size(max = 255)
    @Schema(description = "账户英文名称")
    private String accountNameEn;

    @NotBlank
    @Size(max = 3)
    @Schema(description = "币别代码")
    private String currencyCode;

    @Schema(description = "本币别默认账户")
    private Boolean defaulted;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;
}
