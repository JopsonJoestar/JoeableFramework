package com.joeableframework.ecwms.modules.stock.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_stock_used")
@Schema(description = "库存占用表")
public class StockUsed extends CrudEntity {

    @TableId(value = "stock_used_id")
    @Schema(description = "库存占用主键")
    private String stockUsedId;

    @TableField(value = "locner_move_item_id")
    @Schema(description = "移仓明细主键")
    private String locnerMoveItemId;

    @TableField(value = "locout_job_task_item_id")
    @Schema(description = "出库作业任务明细主键")
    private String locoutJobTaskItemId;

    @TableField(value = "stock_item_id")
    @Schema(description = "库存明细主键")
    private String stockItemId;

    @TableField(value = "used_qty")
    @Schema(description = "当前占用数量")
    private BigDecimal usedQty;

    @TableField(value = "in_qty")
    @Schema(description = "累计增加的占用量，含拣货转入")
    private BigDecimal inQty;

    @TableField(value = "out_qty")
    @Schema(description = "累计拣货或移仓转出量")
    private BigDecimal outQty;

    @TableField(value = "release_qty")
    @Schema(description = "累计取消释放量")
    private BigDecimal releaseQty;

    @TableField(value = "load_qty")
    @Schema(description = "累计实际装车量")
    private BigDecimal loadQty;

    @TableField(value = "used_time")
    @Schema(description = "最近增加占用的时间")
    private LocalDateTime usedTime;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;
}
