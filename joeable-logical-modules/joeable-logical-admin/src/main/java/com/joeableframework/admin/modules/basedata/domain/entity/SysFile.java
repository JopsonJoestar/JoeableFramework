package com.joeableframework.admin.modules.basedata.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "sys_file")
@Schema(description = "系统文件")
public class SysFile extends CrudEntity {

    @TableId(value = "sys_file_id")
    @Schema(description = "文件主键")
    private String sysFileId;

    @TableField(value = "platform")
    @Schema(description = "存储平台")
    private String platform;

    @TableField(value = "file_url")
    @Schema(description = "文件地址")
    private String fileUrl;

    @TableField(value = "base_path")
    @Schema(description = "基础存储路径")
    private String basePath;

    @TableField(value = "file_path")
    @Schema(description = "存储路径")
    private String filePath;

    @TableField(value = "file_name")
    @Schema(description = "存储文件名")
    private String fileName;

    @TableField(value = "original_file_name")
    @Schema(description = "原始文件名")
    private String originalFileName;

    @TableField(value = "file_ext")
    @Schema(description = "文件扩展名")
    private String fileExt;

    @TableField(value = "file_size")
    @Schema(description = "文件大小，字节")
    private Long fileSize;

    @TableField(value = "content_type")
    @Schema(description = "文件 MIME 类型")
    private String contentType;

    @TableField(value = "object_type")
    @Schema(description = "所属业务对象类型")
    private String objectType;

    @TableField(value = "object_id")
    @Schema(description = "所属业务对象标识")
    private String objectId;

    @TableField(value = "th_file_url")
    @Schema(description = "缩略图地址")
    private String thFileUrl;

    @TableField(value = "th_file_name")
    @Schema(description = "缩略图存储文件名")
    private String thFileName;

    @TableField(value = "th_file_size")
    @Schema(description = "缩略图大小，字节")
    private Long thFileSize;

    @TableField(value = "th_content_type")
    @Schema(description = "缩略图 MIME 类型")
    private String thContentType;

    @TableField(value = "metadata")
    @Schema(description = "文件元数据")
    private String metadata;

    @TableField(value = "user_metadata")
    @Schema(description = "文件用户元数据")
    private String userMetadata;

    @TableField(value = "th_metadata")
    @Schema(description = "缩略图元数据")
    private String thMetadata;

    @TableField(value = "th_user_metadata")
    @Schema(description = "缩略图用户元数据")
    private String thUserMetadata;

    @TableField(value = "file_attr")
    @Schema(description = "文件附加属性")
    private String fileAttr;

    @TableField(value = "hash_info")
    @Schema(description = "文件哈希信息")
    private String hashInfo;

    @TableField(value = "file_acl")
    @Schema(description = "文件访问控制配置")
    private String fileAcl;

    @TableField(value = "th_file_acl")
    @Schema(description = "缩略图访问控制配置")
    private String thFileAcl;

    @TableField(value = "upload_id")
    @Schema(description = "分片上传标识")
    private String uploadId;

    @TableField(value = "upload_status")
    @Schema(description = "分片上传状态")
    private Integer uploadStatus;
}
