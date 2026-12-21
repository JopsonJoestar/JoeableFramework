package com.joeableframework.admin.modules.rights.validation;

import cn.hutool.core.util.StrUtil;
import com.joeableframework.admin.common.enums.AdminUniqueKeyEnum;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResRouteMeta;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.domain.result.ValidationError;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class SysResValidator {

    private static final Map<String, String> RESERVED_NAMES = Map.of(
            "ReportPreview", "报表预览", "Root", "根布局", "Authentication", "登录认证", "Login", "登录认证",
            "Dashboard", "工作台", "Workspace", "工作台", "Profile", "个人中心", "FallbackNotFound", "异常兜底");

    private final ISysResService sysResService;

    /** 普通写入和逐项导入共用同一套类型、路由及展示配置约束。 */
    public @Nullable ValidationError validateFields(SysResTreeEnum treeCode, SysRes sysRes,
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
        if (treeCode == SysResTreeEnum.SYS_RES_WEB_TREE) {
            if (path != null && !"/".equals(path) && !path.matches("/?[\\w-]+(?:/[\\w-]+)*")) {
                return new ValidationError("routePath", "网页路由路径格式错误");
            }
            if (sysRes.getSysResType() == SysResTypeEnum.MENU && (component == null || !component.matches("(/[\\w-]+)+"))) {
                return new ValidationError("component", "网页菜单必须指定有效的组件路径");
            }
        }
        return null;
    }

    /** 根节点的路径为 ""。无路径目录由前端生成独立路径，其相对子项不会占用静态入口。 */
    public static @Nullable String resolveRoutePath(@Nullable String parentPath, @Nullable String path) {
        if (path == null || path.startsWith("/")) {
            return path;
        }
        return parentPath == null ? null : parentPath + "/" + path;
    }

    public @Nullable KeyConflict validateReservedRoute(SysRes sysRes, SysResTreeEnum tree, @Nullable String parentPath) {
        if (tree != SysResTreeEnum.SYS_RES_WEB_TREE) {
            return null;
        }
        String name = sysRes.getRouteName();
        String resolved = resolveRoutePath(parentPath, sysRes.getRoutePath());
        String component = sysRes.getComponent();
        if (StrUtil.equals(name, "SuperAdminOps") || StrUtil.equals(name, "SysRes") || StrUtil.equals(name, "SysDict")
                || resolved != null && resolved.matches("(?i)/ops(/.*)?")
                || component != null && component.matches("(?i)/(rights/sys-res|basedata/sys-dict)(/.*)?")) {
            return new KeyConflict(ResultCode.RESOURCE_PROTECTED, "超管运维入口由前端静态路由维护");
        }
        if (component != null && component.matches("(?i)/designer/sys-report/(?!index$).*")) {
            return new KeyConflict(ResultCode.RESOURCE_PROTECTED, "报表内部组件不能注册为菜单");
        }
        String nameOwner = name == null ? null : RESERVED_NAMES.get(name);
        if (nameOwner != null) {
            return new KeyConflict(ResultCode.RESOURCE_PROTECTED,
                    "路由名称 " + name + " 已由" + nameOwner + "使用，请更换路由名称");
        }
        if (resolved == null) {
            return null;
        }
        String normalized = resolved.toLowerCase(Locale.ROOT);
        String owner = switch (normalized) {
            case "/" -> "根布局";
            case "/auth" -> "登录认证";
            case "/dashboard", "/dashboard/workspace" -> "工作台";
            case "/designer/report-preview" -> "报表预览";
            case "/system/profile" -> "个人中心";
            default -> normalized.startsWith("/auth/") ? "登录认证" : null;
        };
        if (owner != null) {
            return new KeyConflict(ResultCode.RESOURCE_PROTECTED,
                    "路由路径 " + resolved + " 已由" + owner + "使用，请更换路由路径");
        }
        if (sysRes.getSysResType() == SysResTypeEnum.FOLDER && sysRes.getSysResId() != null) {
            String reservedChild = switch (normalized) {
                case "/system" -> "profile";
                case "/designer" -> "report-preview";
                default -> null;
            };
            if (reservedChild != null && sysResService.existsByParentIdAndRoutePath(sysRes.getSysResId(), reservedChild)) {
                String route = normalized + "/" + reservedChild;
                String page = "profile".equals(reservedChild) ? "个人中心" : "报表预览";
                return new KeyConflict(ResultCode.RESOURCE_PROTECTED,
                        "下级资源的路由路径 " + route + " 已由" + page + "使用，请更换目录或下级资源的路由路径");
            }
        }
        return null;
    }

    public @Nullable KeyConflict validateResourceKeys(SysRes sysRes, @Nullable String resourceId, SysResTreeEnum tree,
                                                      @Nullable String parentPath) {
        var reserved = validateReservedRoute(sysRes, tree, parentPath);
        if (reserved != null) {
            return reserved;
        }
        String name = sysRes.getRouteName();
        if (name != null && sysResService.existsByRootIdAndRouteName(tree.getId(), name, resourceId)) {
            return new KeyConflict(ResultCode.DUPLICATE_RECORD, AdminUniqueKeyEnum.RES_ROUTE_NAME.getMessage());
        }
        String permission = sysRes.getPermission();
        if (permission != null && sysResService.existsByPermission(permission, resourceId)) {
            return new KeyConflict(ResultCode.DUPLICATE_RECORD, AdminUniqueKeyEnum.RES_PERMISSION.getMessage());
        }
        return null;
    }

    @Value
    @Schema(description = "资源路由或权限码冲突")
    public static class KeyConflict {

        @Schema(description = "普通资源维护时返回的业务码")
        ResultCode resultCode;

        @Schema(description = "资源冲突原因")
        String message;
    }
}
