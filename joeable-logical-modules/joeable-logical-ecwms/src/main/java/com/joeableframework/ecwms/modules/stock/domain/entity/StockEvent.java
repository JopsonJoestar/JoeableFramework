package com.joeableframework.ecwms.modules.stock.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.mybatisplus.entity.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@TableName(value = "w_stock_event")
@Schema(description = "库存变动记录表")
public class StockEvent extends BaseEntity {

    @TableId(value = "stock_event_id")
    @Schema(description = "库存变动记录主键")
    private String stockEventId;

    @TableField(value = "event_key", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "业务执行键，同一操作重试不变")
    private String eventKey;

    @TableField(value = "warehouse_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @TableField(value = "sys_org_code", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "归属组织编码")
    private String sysOrgCode;

    @TableField(value = "biz_table", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "来源业务主表名")
    private String bizTable;

    @TableField(value = "biz_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "来源主表主键")
    private String bizId;

    @TableField(value = "biz_no", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "来源业务单号快照")
    private String bizNo;

    @TableField(value = "event_time", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "业务发生时间")
    private LocalDateTime eventTime;

    @TableField(value = "operator_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "操作人主键")
    private String operatorId;

    @TableField(value = "reversed_event_id", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "被完整冲销的原事件主键")
    private String reversedEventId;

    @TableField(value = "request_hash", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "操作内容摘要，识别重复请求")
    private String requestHash;

    @TableField(value = "remark", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "备注")
    private String remark;

    @TableField(value = "create_id", fill = FieldFill.INSERT, updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "创建人主键")
    private String createId;

    @TableField(value = "create_time", fill = FieldFill.INSERT, updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
