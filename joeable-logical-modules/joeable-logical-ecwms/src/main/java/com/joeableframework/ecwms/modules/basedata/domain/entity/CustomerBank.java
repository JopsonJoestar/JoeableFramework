package com.joeableframework.ecwms.modules.basedata.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "b_customer_bank")
@Schema(description = "客户银行账户")
public class CustomerBank extends CrudEntity {

    @TableId(value = "customer_bank_id")
    @Schema(description = "客户银行账户主键")
    private String customerBankId;

    @TableField(value = "customer_id")
    @Schema(description = "客户主键")
    private String customerId;

    @TableField(value = "bank_name_cn")
    @Schema(description = "银行中文名称")
    private String bankNameCn;

    @TableField(value = "bank_name_en")
    @Schema(description = "银行英文名称")
    private String bankNameEn;

    @TableField(value = "account_no")
    @Schema(description = "银行账号")
    private String accountNo;

    @TableField(value = "account_name_cn")
    @Schema(description = "账户中文名称")
    private String accountNameCn;

    @TableField(value = "account_name_en")
    @Schema(description = "账户英文名称")
    private String accountNameEn;

    @TableField(value = "currency_code")
    @Schema(description = "币别代码")
    private String currencyCode;

    @TableField(value = "defaulted")
    @Schema(description = "是否本币别默认账户")
    private Boolean defaulted;

    @TableField(value = "enabled")
    @Schema(description = "是否启用")
    private Boolean enabled;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
