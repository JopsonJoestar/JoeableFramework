package com.joeableframework.admin.modules.rights.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "路由展示设置")
public class SysResRouteMeta {

    @Size(max = 100)
    @Schema(description = "图标")
    private String icon;

    @Schema(description = "隐藏菜单")
    private Boolean hideInMenu;

    @Schema(description = "缓存页面")
    private Boolean keepAlive;
}
