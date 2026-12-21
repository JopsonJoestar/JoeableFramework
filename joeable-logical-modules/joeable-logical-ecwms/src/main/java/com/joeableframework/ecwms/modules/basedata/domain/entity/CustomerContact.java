package com.joeableframework.ecwms.modules.basedata.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.GenderEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "b_customer_contact")
@Schema(description = "客户联系人")
public class CustomerContact extends CrudEntity {

    @TableId(value = "customer_contact_id")
    @Schema(description = "客户联系人主键")
    private String customerContactId;

    @TableField(value = "customer_id")
    @Schema(description = "客户主键")
    private String customerId;

    @TableField(value = "contact_name")
    @Schema(description = "联系人姓名")
    private String contactName;

    @TableField(value = "contact_name_en")
    @Schema(description = "联系人英文姓名")
    private String contactNameEn;

    @TableField(value = "gender")
    @Schema(description = "性别")
    private GenderEnum gender;

    @TableField(value = "duty")
    @Schema(description = "职务")
    private String duty;

    @TableField(value = "phone")
    @Schema(description = "电话")
    private String phone;

    @TableField(value = "mobile")
    @Schema(description = "手机")
    private String mobile;

    @TableField(value = "fax")
    @Schema(description = "传真")
    private String fax;

    @TableField(value = "email")
    @Schema(description = "电子邮箱")
    private String email;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
