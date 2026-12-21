package com.joeableframework.ecwms.modules.cost.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.mybatisplus.entity.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "f_cost_item_rate")
@Schema(description = "费用明细费率快照表")
public class CostItemRate extends BaseEntity {

    @TableId(value = "cost_item_rate_id")
    @Schema(description = "费用明细费率快照主键")
    private String costItemRateId;

    @TableField(value = "cost_item_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "费用明细主键")
    private String costItemId;

    @TableField(value = "cost_rate_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "费率主键")
    private String costRateId;

    @TableField(value = "contract_snapshot", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "合同及适用关系快照")
    private String contractSnapshot;

    @TableField(value = "cost_rate_json", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "费率主表快照")
    private String costRateJson;

    @TableField(value = "cost_rate_range_json", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "费率区间快照")
    private String costRateRangeJson;

    @TableField(value = "item_rate_range_json", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "费用明细命中区间快照")
    private String itemRateRangeJson;

    @TableField(value = "calculation_json", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "计费值、单位换算、公式及舍入过程")
    private String calculationJson;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "create_id", fill = FieldFill.INSERT, updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "创建人主键")
    private String createId;

    @TableField(value = "create_time", fill = FieldFill.INSERT, updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
