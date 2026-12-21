package com.joeableframework.ecwms.modules.basedata.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "b_customer")
@Schema(description = "客户")
public class Customer extends CrudEntity {

    @TableId(value = "customer_id")
    @Schema(description = "客户主键")
    private String customerId;

    @TableField(value = "customer_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "客户代码")
    private String customerCode;

    @TableField(value = "customer_name")
    @Schema(description = "客户名称")
    private String customerName;

    @TableField(value = "customer_name_cn")
    @Schema(description = "客户中文名称")
    private String customerNameCn;

    @TableField(value = "customer_name_en")
    @Schema(description = "客户英文名称")
    private String customerNameEn;

    @TableField(value = "help_code")
    @Schema(description = "助记码")
    private String helpCode;

    @TableField(value = "country_code")
    @Schema(description = "国别代码")
    private String countryCode;

    @TableField(value = "postal_code")
    @Schema(description = "邮政编码")
    private String postalCode;

    @TableField(value = "address")
    @Schema(description = "地址")
    private String address;

    @TableField(value = "parent_customer_id")
    @Schema(description = "父级客户主键")
    private String parentCustomerId;

    @TableField(value = "internal")
    @Schema(description = "是否内部客户")
    private Boolean internal;

    @TableField(value = "sys_org_code")
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "enabled")
    @Schema(description = "是否启用")
    private Boolean enabled;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
