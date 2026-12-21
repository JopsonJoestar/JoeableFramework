package com.joeableframework.ecwms.modules.locout.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.ecwms.common.enums.LocoutAttachmentEnum;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "w_locout_job_attachment")
@Schema(description = "出库作业附件表")
public class LocoutJobAttachment extends CrudEntity {

    @TableId(value = "locout_job_attachment_id")
    @Schema(description = "出库作业附件主键")
    private String locoutJobAttachmentId;

    @TableField(value = "locout_job_id")
    @Schema(description = "出库作业单主键")
    private String locoutJobId;

    @TableField(value = "attachment_type")
    @Schema(description = "附件分类代码")
    private LocoutAttachmentEnum attachmentType;

    @TableField(value = "sys_file_id")
    @Schema(description = "系统文件主键")
    private String sysFileId;

    @TableField(value = "file_name")
    @Schema(description = "文件名快照")
    private String fileName;

    @TableField(value = "content_type")
    @Schema(description = "MIME类型")
    private String contentType;

    @TableField(value = "file_size")
    @Schema(description = "文件大小")
    private Long fileSize;
}
