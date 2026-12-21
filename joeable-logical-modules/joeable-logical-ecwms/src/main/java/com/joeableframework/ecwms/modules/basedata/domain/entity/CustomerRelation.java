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
@TableName(value = "b_customer_relation")
@Schema(description = "客户关系")
public class CustomerRelation extends CrudEntity {

    @TableId(value = "customer_relation_id")
    @Schema(description = "客户关系主键")
    private String customerRelationId;

    @TableField(value = "entruster_id")
    @Schema(description = "委托人主键")
    private String entrusterId;

    @TableField(value = "customer_id")
    @Schema(description = "关联客户主键")
    private String customerId;

    @TableField(value = "customer_type")
    @Schema(description = "关联客户承担的角色")
    private CustomerTypeEnum customerType;

    @TableField(value = "enabled")
    @Schema(description = "是否启用")
    private Boolean enabled;

    @TableField(value = "remark")
    @Schema(description = "备注")
    private String remark;
}
