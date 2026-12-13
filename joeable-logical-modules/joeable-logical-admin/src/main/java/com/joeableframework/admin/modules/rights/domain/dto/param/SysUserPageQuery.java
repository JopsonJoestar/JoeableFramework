package com.joeableframework.admin.modules.rights.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "系统用户分页查询")
public class SysUserPageQuery extends PageQuery {

    @Size(max = 50)
    @Schema(description = "登录账号，精确匹配")
    private String sysUserCode;

    @Size(max = 100)
    @Schema(description = "显示名称，模糊匹配")
    private String sysUserName;

    @Schema(description = "启用状态")
    private Boolean enabled;

    @Size(min = 1, max = 32)
    @Schema(description = "筛选组织及其下级")
    private String sysOrgId;

    @Schema(description = "仅查询未分配身份的用户")
    private Boolean unassigned;
}
