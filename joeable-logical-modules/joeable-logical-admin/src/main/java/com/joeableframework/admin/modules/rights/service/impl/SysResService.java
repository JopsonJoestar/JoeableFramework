package com.joeableframework.admin.modules.rights.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.admin.modules.rights.convert.SysResConvert;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResManageNode;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResManageTree;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResMenu;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResNode;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResRow;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResTree;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import com.joeableframework.admin.modules.rights.mapper.SysResMapper;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.mybatisplus.service.CrudService;
import com.joeableframework.security.constant.SecurityConstant;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysResService extends CrudService<SysResMapper, SysRes> implements ISysResService {

    private static final List<String> ROOT_IDS = Arrays.stream(SysResTreeEnum.values()).map(SysResTreeEnum::getId).toList();

    private final SysResConvert sysResConvert;

    @Override
    public List<SysRes> listByRootId(String rootId) {
        return list(Wrappers.<SysRes>lambdaQuery()
                .select(SysRes::getSysResId, SysRes::getParentId, SysRes::getSysResName, SysRes::getSysResType,
                        SysRes::getRouteName, SysRes::getRoutePath, SysRes::getComponent, SysRes::getRouteMeta,
                        SysRes::getPermission, SysRes::getSortNo, SysRes::getEnabled, SysRes::getRemark, SysRes::getUpdateTime)
                .eq(SysRes::getSysAppId, rootId)
                .orderByAsc(SysRes::getSortNo, SysRes::getSysResId));
    }

    @Override
    public SysResManageTree getManageTreeByRootId(String rootId) {
        var nodes = listByRootId(rootId).stream().map(sysResConvert::toManageNode).toList();
        return new SysResManageTree(rootId, buildTree(rootId, nodes,
                SysResManageNode::getParentId, SysResManageNode::getSysResId, SysResManageNode::setChildren));
    }

    @Override
    public SysResTree getTreeByRootId(String rootId) {
        var nodes = listByRootId(rootId).stream().map(sysResConvert::toNode).toList();
        return new SysResTree(rootId, buildTree(rootId, nodes,
                SysResNode::getParentId, SysResNode::getSysResId, SysResNode::setChildren));
    }

    private static <T> List<T> buildTree(String rootId, List<T> nodes, Function<T, String> parentId,
                                         Function<T, String> id, BiConsumer<T, List<T>> setChildren) {
        Map<String, List<T>> children = nodes.stream()
                .filter(node -> parentId.apply(node) != null)
                .collect(Collectors.groupingBy(parentId, () -> new TreeMap<>(String.CASE_INSENSITIVE_ORDER), Collectors.toList()));
        for (T node : nodes) {
            setChildren.accept(node, children.getOrDefault(id.apply(node), new ArrayList<>()));
        }
        return children.getOrDefault(rootId, List.of());
    }

    @Override
    public List<SysResRow> listSelfAndParentBySysResId(String sysResId) {
        return getBaseMapper().listSelfAndParentBySysResId(sysResId);
    }

    @Override
    public boolean existsByRootIdAndRouteName(String rootId, String routeName, @Nullable String excludeId) {
        return exists(Wrappers.<SysRes>lambdaQuery()
                .eq(SysRes::getSysAppId, rootId)
                .eq(SysRes::getRouteName, routeName)
                .ne(excludeId != null, SysRes::getSysResId, excludeId));
    }

    @Override
    public boolean existsByPermission(String permission, @Nullable String excludeId) {
        return exists(Wrappers.<SysRes>lambdaQuery()
                .eq(SysRes::getPermission, permission)
                .ne(excludeId != null, SysRes::getSysResId, excludeId));
    }

    @Override
    public Set<String> listExistingPermissions(Set<String> permissions) {
        var existing = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        for (var batch : CollUtil.split(permissions, 1000)) {
            existing.addAll(getBaseMapper().<String>selectObjs(Wrappers.<SysRes>lambdaQuery()
                    .select(SysRes::getPermission).in(SysRes::getPermission, batch)));
        }
        return existing;
    }

    @Override
    public boolean existsBySysResId(String sysResId) {
        return exists(Wrappers.<SysRes>lambdaQuery().eq(SysRes::getSysResId, sysResId));
    }

    @Override
    public boolean existsByParentId(String parentId) {
        return exists(Wrappers.<SysRes>lambdaQuery().eq(SysRes::getParentId, parentId));
    }

    @Override
    public boolean existsByParentIdAndRoutePath(String parentId, String routePath) {
        return exists(Wrappers.<SysRes>lambdaQuery()
                .eq(SysRes::getParentId, parentId)
                .eq(SysRes::getRoutePath, routePath));
    }

    @Override
    public boolean updateEnabledById(SysRes sysRes, Boolean enabled) {
        return updateFieldsById(sysRes, fields -> fields.set(SysRes::getEnabled, enabled));
    }

    private List<SysRes> listEnabledMenusByRootId(String rootId) {
        return list(Wrappers.<SysRes>lambdaQuery()
                .select(SysRes::getSysResId, SysRes::getParentId, SysRes::getSysResName, SysRes::getSysResType,
                        SysRes::getRouteName, SysRes::getRoutePath, SysRes::getComponent, SysRes::getRouteMeta)
                .eq(SysRes::getSysAppId, rootId)
                .eq(SysRes::getEnabled, true)
                .in(SysRes::getSysResType, SysResTypeEnum.FOLDER, SysResTypeEnum.MENU)
                .orderByAsc(SysRes::getSortNo, SysRes::getSysResId));
    }

    @Override
    public List<SysResMenu> listMenusByRootId(String rootId, boolean allMenus, Set<String> grantedIds) {
        if (!allMenus && grantedIds.isEmpty()) {
            return List.of();
        }
        Map<String, List<SysResMenu>> children = listEnabledMenusByRootId(rootId).stream()
                .filter(node -> node.getParentId() != null)
                .filter(node -> allMenus || node.getSysResType() == SysResTypeEnum.FOLDER
                        || grantedIds.contains(node.getSysResId()))
                .map(sysResConvert::toMenu)
                .collect(Collectors.groupingBy(SysResMenu::getParentId,
                        () -> new TreeMap<>(String.CASE_INSENSITIVE_ORDER), Collectors.toList()));
        return buildMenuTree(rootId, children);
    }

    private List<SysResMenu> buildMenuTree(String parentId, Map<String, List<SysResMenu>> children) {
        List<SysResMenu> menus = new ArrayList<>();
        for (SysResMenu node : children.getOrDefault(parentId, List.of())) {
            boolean folder = node.getSysResType() == SysResTypeEnum.FOLDER;
            node.setChildren(folder ? buildMenuTree(node.getSysResId(), children) : List.of());
            if (folder && node.getChildren().isEmpty()) {
                continue;
            }
            menus.add(node);
        }
        return menus;
    }

    @Override
    public Set<String> listPermissionsBySysRoleId(String sysRoleId, String sysRoleCode) {
        return getBaseMapper().listPermissionsBySysRoleId(sysRoleId, SecurityConstant.ADMINISTRATOR.equals(sysRoleCode),
                ROOT_IDS);
    }
}
