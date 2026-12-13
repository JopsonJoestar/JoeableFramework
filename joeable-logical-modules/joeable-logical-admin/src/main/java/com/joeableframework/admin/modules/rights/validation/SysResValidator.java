package com.joeableframework.admin.modules.rights.validation;

import cn.hutool.core.util.StrUtil;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResRouteMeta;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import com.joeableframework.core.domain.result.ValidationError;
import org.jspecify.annotations.Nullable;

public final class SysResValidator {

    private SysResValidator() {
    }

    /** 普通写入和逐项导入共用同一套类型、路由及展示配置约束。 */
    public static @Nullable ValidationError validateFields(SysResTreeEnum treeCode, SysRes sysRes,
                                                           @Nullable SysResRouteMeta routeMeta) {
        String path = sysRes.getRoutePath();
        String component = sysRes.getComponent();
        if (sysRes.getSysResType() == SysResTypeEnum.BUTTON) {
            if (sysRes.getPermission() == null || sysRes.getRouteName() != null || path != null
                    || component != null || routeMeta != null) {
                return new ValidationError(sysRes.getPermission() == null ? "permission" : null,
                        "按钮必须指定权限码且不能设置路由、组件或展示配置");
            }
            return null;
        }
        if (sysRes.getSysResType() == SysResTypeEnum.FOLDER) {
            if (sysRes.getPermission() != null || component != null || routeMeta != null && routeMeta.getKeepAlive() != null) {
                return new ValidationError(null, "目录不能设置权限码、组件或页面缓存");
            }
        } else {
            boolean missingRouteName = StrUtil.isBlank(sysRes.getRouteName());
            if (missingRouteName || StrUtil.isBlank(path)) {
                return new ValidationError(missingRouteName ? "routeName" : "routePath", "菜单必须指定路由名称和路径");
            }
        }
        if (treeCode == SysResTreeEnum.SYS_RES_WEB_ROOT) {
            if (path != null && !path.matches("/?[\\w-]+(?:/[\\w-]+)*")) {
                return new ValidationError("routePath", "网页路由路径格式错误");
            }
            if (sysRes.getSysResType() == SysResTypeEnum.MENU && (component == null || !component.matches("(/[\\w-]+)+"))) {
                return new ValidationError("component", "网页菜单必须指定有效的组件路径");
            }
        }
        return null;
    }
}
