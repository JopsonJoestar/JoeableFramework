package com.joeableframework.ecwms.modules.cost.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.RentMethodEnum;
import com.joeableframework.ecwms.common.enums.RentStartEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "f_cost_contract")
@Schema(description = "计费合同表")
public class CostContract extends CrudEntity {

    @TableId(value = "cost_contract_id")
    @Schema(description = "计费合同主键")
    private String costContractId;

    @TableField(value = "contract_no", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "合同编号")
    private String contractNo;

    @TableField(value = "revision_no", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "合同版本号")
    private Integer revisionNo;

    @TableField(value = "contract_name", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "合同名称")
    private String contractName;

    @TableField(value = "warehouse_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "entruster_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "委托人主键")
    private String entrusterId;

    @TableField(value = "shipper_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "货主主键")
    private String shipperId;

    @TableField(value = "cost_customer_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "结算客户主键")
    private String costCustomerId;

    @TableField(value = "ie_tag", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "收支方向")
    private CostDirectionEnum ieTag;

    @TableField(value = "settlement_day", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "每月账期起始日，超出月末时取月末")
    private Integer settlementDay;

    @TableField(value = "free_days", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "免租天数")
    private Integer freeDays;

    @TableField(value = "rent_start", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "免租起算方式")
    private RentStartEnum rentStart;

    @TableField(value = "service_role", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "支出结算的实际服务角色")
    private String serviceRole;

    @TableField(value = "currency_code", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "币别代码")
    private String currencyCode;

    @TableField(value = "rent_method", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "仓租日计量方式")
    private RentMethodEnum rentMethod;

    @TableField(value = "effective_start_time", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "生效开始时间")
    private LocalDateTime effectiveStartTime;

    @TableField(value = "effective_end_time", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "生效结束时间")
    private LocalDateTime effectiveEndTime;

    @TableField(value = "audit_id", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "审核人主键")
    private String auditId;

    @TableField(value = "audit_time", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @TableField(value = "enabled", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "是否启用")
    private Boolean enabled;

    @TableField(value = "remark", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "备注")
    private String remark;
}
