package com.joeableframework.mybatisplus.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.Version;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "带审计字段、乐观锁和逻辑删除的实体基类")
public abstract class CrudEntity extends BaseEntity {

    @Schema(description = "创建人用户 ID")
    @TableField(value = "create_id", fill = FieldFill.INSERT, updateStrategy = FieldStrategy.NEVER)
    private String createId;

    @Schema(description = "创建时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT, updateStrategy = FieldStrategy.NEVER)
    private LocalDateTime createTime;

    @Schema(description = "最近更新人用户 ID")
    @TableField(value = "update_id", updateStrategy = FieldStrategy.NOT_NULL)
    private String updateId;

    @Schema(description = "最近更新时间")
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @Schema(description = "乐观锁版本号", example = "0")
    @TableField(value = "version", fill = FieldFill.INSERT, updateStrategy = FieldStrategy.NOT_NULL)
    @Version
    private Long version;

    @Schema(description = "逻辑删除状态，默认 0 为有效，NULL 为已删除", example = "0")
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    @TableLogic
    private Integer deleted;
}
