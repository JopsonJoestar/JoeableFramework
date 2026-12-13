package com.joeableframework.admin.modules.rights.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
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
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysResService extends CrudService<SysResMapper, SysRes> implements ISysResService {

    private static final List<String> ROOT_IDS = Arrays.stream(SysResTreeEnum.values()).map(SysResTreeEnum::getId).toList();

    private final JsonMapper jsonMapper;

    @Override
    public SysResTree getTreeByRootId(String rootId) {
        List<SysResNode> nodes = getBaseMapper().listByRootId(rootId);
        Map<String, List<SysResNode>> children = nodes.stream().collect(Collectors.groupingBy(SysResNode::getParentId));
        for (SysResNode node : nodes) {
            node.setChildren(children.getOrDefault(node.getSysResId(), new ArrayList<>()));
        }
        return new SysResTree(rootId, children.getOrDefault(rootId, List.of()));
    }

    @Override
    public List<SysResRow> listSelfAndAncestorsBySysResId(String sysResId) {
        return getBaseMapper().listSelfAndAncestorsBySysResId(sysResId);
    }

    @Override
    public List<Integer> listDuplicateRouteNameIndexes(List<String> routeNames) {
        if (routeNames.size() < 2) {
            return List.of();
        }
        return getBaseMapper().listDuplicateRouteNameIndexes(jsonMapper.writeValueAsString(routeNames));
    }

    @Override
    public boolean existsByRootIdAndRouteName(String rootId, String routeName, @Nullable String excludeId) {
        return getBaseMapper().existsByRootIdAndRouteName(rootId, routeName, excludeId);
    }

    @Override
    public boolean existsByPermission(String permission, @Nullable String excludeId) {
        return getBaseMapper().existsByPermission(permission, excludeId);
    }

    @Override
    public boolean existsRoleAuthBySysResId(String sysResId) {
        return getBaseMapper().existsRoleAuthBySysResId(sysResId);
    }

    @Override
    public boolean existsByParentId(String parentId) {
        return exists(Wrappers.<SysRes>lambdaQuery().eq(SysRes::getParentId, parentId));
    }

    @Override
    public boolean updateEnabledById(SysRes sysRes, Boolean enabled) {
        return updateFieldsById(sysRes, fields -> fields.set(SysRes::getEnabled, enabled));
    }

    @Override
    public List<SysResMenu> listWebsiteMenusBySysRoleId(String sysRoleId, String sysRoleCode) {
        String root = SysResTreeEnum.SYS_RES_WEB_ROOT.getId();
        List<SysResMenu> resources = getBaseMapper().listWebsiteMenusBySysRoleId(
                sysRoleId, SecurityConstant.ADMINISTRATOR.equals(sysRoleCode), root);
        Map<String, List<SysResMenu>> children = resources.stream()
                .collect(Collectors.groupingBy(SysResMenu::getParentId));
        return buildMenuTree(root, children);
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
