package com.joeableframework.admin.modules.rights.importer;

import com.joeableframework.admin.common.enums.AdminUniqueKeyEnum;
import com.joeableframework.admin.common.enums.SysResImportActionEnum;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.admin.modules.rights.convert.SysResConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResImportNode;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResImportParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResImportItem;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResImportResult;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.admin.modules.rights.validation.SysResValidator;
import com.joeableframework.core.domain.result.ValidationError;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.StringJoiner;
import java.util.TreeMap;

@Component
@RequiredArgsConstructor
public class SysResImportPlanner {

    private final ISysResService sysResService;
    private final SysResConvert sysResConvert;
    private final JsonMapper jsonMapper;
    private final Validator validator;
    private final SysResValidator sysResValidator;

    public ImportPlan plan(SysResImportParam param) {
        var check = new ImportCheck(param.getTreeCode());
        check.indexResources(sysResService.listByRootId(param.getTreeCode().getId()));
        check.inspectChildren(param.getChildren(), "", null, "");
        return check.buildPlan();
    }

    @Value
    @Schema(description = "单次资源导入的校验结果和写入顺序")
    public static class ImportPlan {

        @Schema(description = "导入统计及逐项明细")
        SysResImportResult result;

        @Schema(description = "父级在前的待新增资源，存在冲突时为空")
        List<PendingResource> pendingResources;
    }

    @Value
    @Schema(description = "待新增资源及其父级")
    public static class PendingResource {

        @Schema(description = "资源在导入配置中的路径")
        String path;

        @Schema(description = "待新增资源")
        SysRes sysRes;

        @Nullable
        @Schema(description = "已有或待新增的父实体，首层资源为空")
        SysRes parent;
    }

    @Value
    @Schema(description = "通过节点校验的导入候选")
    private static class Candidate {
        @Schema(description = "原始明细下标")
        int itemIndex;

        @Schema(description = "导入期望值")
        SysRes resource;

        @Nullable
        @Schema(description = "同级精确匹配的已有资源")
        SysRes saved;

        @Nullable
        @Schema(description = "导入配置中的父资源，首层为空")
        SysRes parent;
    }

    @RequiredArgsConstructor
    private final class ImportCheck {
        private final SysResTreeEnum tree;
        private final Map<String, SysRes> existingRoutes = new HashMap<>();
        private final Map<String, SysRes> existingPermissions = new HashMap<>();
        private final Map<String, Set<String>> foldersWithoutRoute = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        private final Set<String> permissions = new HashSet<>();
        private final List<SysResImportItem> items = new ArrayList<>();
        private final List<Candidate> candidates = new ArrayList<>();

        private void indexResources(List<SysRes> resources) {
            for (SysRes resource : resources) {
                if (resource.getRouteName() != null) {
                    existingRoutes.put(resource.getRouteName(), resource);
                } else if (resource.getSysResType() == SysResTypeEnum.FOLDER && resource.getParentId() != null) {
                    foldersWithoutRoute.computeIfAbsent(resource.getParentId(), id -> new HashSet<>())
                            .add(resource.getSysResName());
                }
                if (resource.getPermission() != null) {
                    existingPermissions.put(resource.getPermission(), resource);
                }
            }
        }

        private ImportPlan buildPlan() {
            checkResourceKeys();
            List<SysResImportItem> conflicts = items.stream()
                    .filter(item -> item.getAction() == SysResImportActionEnum.CONFLICT).toList();
            if (!conflicts.isEmpty()) {
                return new ImportPlan(new SysResImportResult(0, 0, conflicts.size(), conflicts), List.of());
            }
            List<PendingResource> pendingResources = new ArrayList<>();
            for (var candidate : candidates) {
                var item = items.get(candidate.getItemIndex());
                SysRes resource = candidate.getResource();
                if (candidate.getSaved() != null) {
                    items.set(candidate.getItemIndex(), new SysResImportItem(item.getPath(), item.getSysResType(),
                            SysResImportActionEnum.SKIP, differences(candidate.getSaved(), resource)));
                } else {
                    pendingResources.add(new PendingResource(item.getPath(), resource, candidate.getParent()));
                }
            }
            int created = pendingResources.size();
            var result = new SysResImportResult(created, items.size() - created, 0, List.copyOf(items));
            return new ImportPlan(result, List.copyOf(pendingResources));
        }

        private void checkResourceKeys() {
            var newPermissions = new LinkedHashSet<String>();
            for (var candidate : candidates) {
                SysRes resource = candidate.getResource();
                if (candidate.getSaved() == null && resource.getPermission() != null) {
                    newPermissions.add(resource.getPermission());
                }
            }
            Set<String> occupied = newPermissions.isEmpty() ? Set.of() : sysResService.listExistingPermissions(newPermissions);
            Set<String> importedRoutes = new HashSet<>();
            for (var candidate : candidates) {
                SysRes resource = candidate.getResource();
                String routeName = resource.getRouteName();
                String problem;
                if (candidate.getSaved() == null && existingRoutes.containsKey(routeName)) {
                    problem = AdminUniqueKeyEnum.RES_ROUTE_NAME.getMessage();
                } else if (candidate.getSaved() == null && resource.getPermission() != null
                        && occupied.contains(resource.getPermission())) {
                    problem = AdminUniqueKeyEnum.RES_PERMISSION.getMessage();
                } else if (routeName != null && !importedRoutes.add(routeName)) {
                    problem = "文件中路由名称重复";
                } else {
                    continue;
                }
                var item = items.get(candidate.getItemIndex());
                items.set(candidate.getItemIndex(), new SysResImportItem(item.getPath(), item.getSysResType(),
                        SysResImportActionEnum.CONFLICT, problem));
            }
        }

        private void inspectChildren(List<JsonNode> nodes, String prefix, @Nullable SysRes parent,
                                     @Nullable String parentPath) {
            String parentId = parent == null ? tree.getId() : parent.getSysResId();
            Set<String> unnamedFolders = parentId == null ? Set.of() : foldersWithoutRoute.getOrDefault(parentId, Set.of());
            for (JsonNode input : nodes) {
                if (input == null || !input.isObject()) {
                    items.add(new SysResImportItem(prefix, null, SysResImportActionEnum.CONFLICT, "资源节点必须是对象"));
                    continue;
                }
                String path = prefix + input.path("sysResName").asString("");
                SysResImportNode node;
                try {
                    // 单个节点的编码或类型不合法时，继续检查其余节点。
                    node = jsonMapper.treeToValue(input, SysResImportNode.class);
                } catch (JacksonException invalid) {
                    items.add(new SysResImportItem(path, null, SysResImportActionEnum.CONFLICT, "资源类型或字段取值无效"));
                    continue;
                }
                SysRes sysRes = sysResConvert.toEntity(node);
                SysResTypeEnum type = sysRes.getSysResType();
                SysRes match = type == SysResTypeEnum.BUTTON ? existingPermissions.get(node.getPermission())
                        : existingRoutes.get(node.getRouteName());
                // 待新增父级尚无主键，不能匹配到其他父级下的资源。
                if (match != null && (parentId == null || !parentId.equalsIgnoreCase(match.getParentId()))) {
                    match = null;
                }
                SysResTypeEnum parentType = parent == null ? SysResTypeEnum.FOLDER : parent.getSysResType();
                String problem = inspectNode(node, sysRes, match, unnamedFolders, parentType, parentPath);
                if (problem != null) {
                    items.add(new SysResImportItem(path, type, SysResImportActionEnum.CONFLICT, problem));
                } else {
                    sysResConvert.mergeRouteMeta(sysRes, node.getRouteMeta(), jsonMapper);
                    candidates.add(new Candidate(items.size(), sysRes, match, parent));
                    items.add(new SysResImportItem(path, type,
                            match == null ? SysResImportActionEnum.CREATE : SysResImportActionEnum.SKIP, null));
                }
                if (node.getChildren() != null) {
                    // 匹配到的目录只展示差异，子项必须按实际保留的父级路径校验。
                    SysRes retained = match == null ? sysRes : match;
                    inspectChildren(node.getChildren(), path + " / ", retained,
                            SysResValidator.resolveRoutePath(parentPath, retained.getRoutePath()));
                }
            }
        }

        private @Nullable String inspectNode(SysResImportNode node, SysRes sysRes, @Nullable SysRes match,
                                              Set<String> unnamedFolders, SysResTypeEnum parentType,
                                              @Nullable String parentPath) {
            var issues = validator.validate(node);
            if (!issues.isEmpty()) {
                var issue = issues.iterator().next();
                return issue.getPropertyPath() + " " + issue.getMessage();
            }
            ValidationError error = sysResValidator.validateFields(tree, sysRes, node.getRouteMeta());
            if (error != null) {
                return error.getMessage();
            }
            SysResTypeEnum type = node.getSysResType();
            if (parentType != (type == SysResTypeEnum.BUTTON ? SysResTypeEnum.MENU : SysResTypeEnum.FOLDER)) {
                return "资源层级不合法";
            }
            if (type == SysResTypeEnum.FOLDER) {
                if (node.getRouteName() == null) {
                    return "导入目录必须指定路由名称";
                }
                if (match == null && unnamedFolders.contains(node.getSysResName())) {
                    return "存在无路由名称的同名目录，请先处理";
                }
            }
            if (node.getPermission() != null && !permissions.add(node.getPermission().toLowerCase(Locale.ROOT))) {
                return "文件中权限码重复";
            }
            if (match != null && (type != match.getSysResType()
                    || !Objects.equals(node.getPermission(), match.getPermission()))) {
                return "已有资源的类型或权限码不一致";
            }
            var conflict = sysResValidator.validateReservedRoute(sysRes, tree, parentPath);
            return conflict == null ? null : conflict.getMessage();
        }

        private String differences(SysRes saved, SysRes expected) {
            var before = jsonMapper.readTree(jsonMapper.writeValueAsString(sysResConvert.toDetail(saved)));
            var after = jsonMapper.readTree(jsonMapper.writeValueAsString(sysResConvert.toDetail(expected)));
            StringJoiner changes = new StringJoiner("，");
            for (String key : List.of("sysResName", "routePath", "component", "sortNo", "enabled", "remark", "routeMeta")) {
                if (!Objects.equals(before.get(key), after.get(key))) {
                    changes.add(key + " [" + before.get(key) + " → " + after.get(key) + "]");
                }
            }
            return changes.toString();
        }
    }
}
