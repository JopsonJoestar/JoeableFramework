package com.joeableframework.admin.modules.system.domain.dto.result;

import com.joeableframework.admin.modules.rights.domain.dto.result.SysResMenu;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;

@Value
@Schema(description = "当前登录上下文")
public class LoginContextResult {

    @Schema(description = "当前权限身份")
    SysRightsDetail currentRights;

    @Nullable
    @Schema(description = "本人头像文件 ID")
    String avatarFileId;

    @Schema(description = "当前角色的有效权限码")
    Set<String> permissions;

    @Schema(description = "当前角色的网页菜单树")
    List<SysResMenu> menus;
}
