package com.joeableframework.admin.modules.basedata.domain.entity;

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
@TableName(value = "sys_file_part")
@Schema(description = "系统文件分片")
public class SysFilePart extends CrudEntity {

    @TableId(value = "sys_file_part_id")
    @Schema(description = "文件分片主键")
    private String sysFilePartId;

    @TableField(value = "platform")
    @Schema(description = "存储平台")
    private String platform;

    @TableField(value = "upload_id")
    @Schema(description = "分片上传标识")
    private String uploadId;

    @TableField(value = "part_number")
    @Schema(description = "分片编号")
    private Integer partNumber;

    @TableField(value = "part_size")
    @Schema(description = "分片大小，字节")
    private Long partSize;

    @TableField(value = "e_tag", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "分片 ETag")
    private String eTag;

    @TableField(value = "hash_info", updateStrategy = FieldStrategy.ALWAYS)
    @Schema(description = "分片哈希信息")
    private String hashInfo;
}
