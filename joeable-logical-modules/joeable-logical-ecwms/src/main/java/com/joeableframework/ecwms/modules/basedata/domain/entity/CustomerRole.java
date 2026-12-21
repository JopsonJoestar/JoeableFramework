package com.joeableframework.ecwms.modules.basedata.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "b_customer_role")
@Schema(description = "客户角色")
public class CustomerRole extends CrudEntity {

    @TableId(value = "customer_role_id")
    @Schema(description = "客户角色主键")
    private String customerRoleId;

    @TableField(value = "customer_id")
    @Schema(description = "客户主键")
    private String customerId;

    @TableField(value = "customer_type")
    @Schema(description = "客户类型")
    private CustomerTypeEnum customerType;
}
