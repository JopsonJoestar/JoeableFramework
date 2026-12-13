package com.joeableframework.admin.modules.rights.domain.dto.result;

import com.joeableframework.admin.common.enums.SysOrgTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "组织列表及详情")
public class SysOrgRow {

    @Schema(description = "组织 ID")
    private String sysOrgId;

    @Schema(description = "上级 ID")
    private String parentId;

    @Schema(description = "组织类型")
    private SysOrgTypeEnum sysOrgType;

    @Schema(description = "组织编码")
    private String sysOrgCode;

    @Schema(description = "组织名称")
    private String sysOrgName;

    @Schema(description = "排序号")
    private Integer sortNo;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "是否启用")
    private Boolean enabled;
}
