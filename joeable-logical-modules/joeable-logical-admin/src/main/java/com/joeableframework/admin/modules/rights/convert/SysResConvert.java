package com.joeableframework.admin.modules.rights.convert;

import com.joeableframework.admin.modules.rights.domain.dto.param.SysResCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResImportNode;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResRouteMeta;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResDetail;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResManageNode;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResMenu;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResNode;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import org.jspecify.annotations.Nullable;
import org.mapstruct.BeanMapping;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

@Mapper
public interface SysResConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "parentId", source = "parentId")
    @Mapping(target = "sysResType", source = "sysResType")
    @Mapping(target = "sysResName", source = "sysResName")
    @Mapping(target = "routeName", source = "routeName")
    @Mapping(target = "routePath", source = "routePath")
    @Mapping(target = "component", source = "component")
    @Mapping(target = "permission", source = "permission")
    @Mapping(target = "sortNo", source = "sortNo", defaultValue = "0")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    @Mapping(target = "remark", source = "remark")
    SysRes toEntity(SysResCreateParam param);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "sysResType", source = "sysResType")
    @Mapping(target = "sysResName", source = "sysResName")
    @Mapping(target = "routeName", source = "routeName")
    @Mapping(target = "routePath", source = "routePath")
    @Mapping(target = "component", source = "component")
    @Mapping(target = "permission", source = "permission")
    @Mapping(target = "sortNo", source = "sortNo", defaultValue = "0")
    @Mapping(target = "enabled", source = "enabled", defaultValue = "true")
    @Mapping(target = "remark", source = "remark")
    SysRes toEntity(SysResImportNode param);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "parentId", source = "parentId")
    @Mapping(target = "sysResName", source = "sysResName")
    @Mapping(target = "routeName", source = "routeName")
    @Mapping(target = "routePath", source = "routePath")
    @Mapping(target = "component", source = "component")
    @Mapping(target = "permission", source = "permission")
    @Mapping(target = "sortNo", source = "sortNo")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "remark", source = "remark")
    void toEntity(SysResUpdateParam param, @MappingTarget SysRes sysRes);

    SysResDetail toDetail(SysRes sysRes);

    @Mapping(target = "children", ignore = true)
    SysResManageNode toManageNode(SysRes sysRes);

    @Mapping(target = "children", ignore = true)
    SysResNode toNode(SysRes sysRes);

    @Mapping(target = "children", ignore = true)
    SysResMenu toMenu(SysRes sysRes);

    default void mergeRouteMeta(@MappingTarget SysRes sysRes, @Nullable SysResRouteMeta settings,
                                @Context JsonMapper jsonMapper) {
        if (settings == null) {
            return;
        }
        // 仅修改本页面维护的展示属性，保留其他接入端已有的配置。
        ObjectNode meta = sysRes.getRouteMeta() != null && jsonMapper.readTree(sysRes.getRouteMeta()) instanceof ObjectNode existing
                ? existing : jsonMapper.createObjectNode();
        if (settings.getIcon() == null) {
            meta.remove("icon");
        } else {
            meta.put("icon", settings.getIcon());
        }
        if (settings.getHideInMenu() != null) {
            meta.put("hideInMenu", settings.getHideInMenu());
        }
        if (settings.getKeepAlive() != null) {
            meta.put("keepAlive", settings.getKeepAlive());
        }
        sysRes.setRouteMeta(meta.isEmpty() ? null : jsonMapper.writeValueAsString(meta));
    }
}
