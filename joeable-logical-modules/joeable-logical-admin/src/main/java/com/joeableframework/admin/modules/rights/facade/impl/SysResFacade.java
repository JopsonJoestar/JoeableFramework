package com.joeableframework.admin.modules.rights.facade.impl;

import cn.hutool.core.util.EnumUtil;
import com.joeableframework.admin.common.enums.SysResImportActionEnum;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.admin.modules.rights.convert.SysResConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResImportNode;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResImportParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResRouteMeta;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResDetail;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResImportItem;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResImportResult;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResNode;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResRow;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResTree;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import com.joeableframework.admin.modules.rights.facade.ISysResFacade;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.admin.modules.rights.validation.SysResValidator;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.domain.result.ValidationError;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.exception.InvalidArgumentException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.StringJoiner;

@Service
@RequiredArgsConstructor
public class SysResFacade implements ISysResFacade {

    private final ISysResService sysResService;
    private final SysResConvert sysResConvert;
    private final JsonMapper jsonMapper;
    private final Validator validator;

    @Override
    public SysResTree doGetTree(SysResTreeEnum treeCode) {
        return sysResService.getTreeByRootId(treeCode.getId());
    }

    @Override
    public @Nullable SysResDetail doGetById(String sysResId) {
        return sysResService.getOptById(sysResId)
                .map(sysRes -> sysResConvert.toDetail(sysRes, sysResService.existsRoleAuthBySysResId(sysResId)))
                .orElse(null);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doCreate(SysResCreateParam param) {
        SysRes sysRes = sysResConvert.toEntity(param);
        R<String> conflict = validatePlacementAndKeys(sysRes, param.getTreeCode(), param.getRouteMeta(), null);
        if (conflict != null) {
            return conflict;
        }
        mergeRouteMeta(sysRes, param.getRouteMeta());
        if (!sysResService.save(sysRes)) {
            return R.fail(ResultCode.DATA_WRITE_FAILED);
        }
        return R.ok(sysRes.getSysResId());
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doUpdateById(SysResUpdateParam param) {
        SysRes sysRes = sysResService.getOptById(param.getSysResId()).orElse(null);
        if (sysRes == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        if (sysRes.getSysResType() != param.getSysResType()) {
            return R.fail(ResultCode.IMMUTABLE_FIELD, "资源类型创建后不可修改");
        }
        if (!Objects.equals(sysRes.getPermission(), param.getPermission())
                && sysResService.existsRoleAuthBySysResId(sysRes.getSysResId())) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "请先撤销角色授权再修改权限码");
        }
        String previousParentId = sysRes.getParentId();
        sysResConvert.toEntity(param, sysRes);
        R<String> conflict = validatePlacementAndKeys(sysRes, param.getTreeCode(), param.getRouteMeta(), previousParentId);
        if (conflict != null) {
            return conflict;
        }
        mergeRouteMeta(sysRes, param.getRouteMeta());
        if (!sysResService.updateById(sysRes)) {
            return R.fail(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(sysRes.getSysResId());
    }

    private @Nullable R<String> validatePlacementAndKeys(SysRes sysRes, SysResTreeEnum tree,
                                                          @Nullable SysResRouteMeta routeMeta,
                                                          @Nullable String previousParentId) {
        ValidationError error = SysResValidator.validateFields(tree, sysRes, routeMeta);
        if (error != null) {
            throw new InvalidArgumentException(error);
        }
        String rootId = tree.getId();
        String parentId = sysRes.getParentId();
        String resourceId = sysRes.getSysResId();
        if (resourceId != null && !Objects.equals(previousParentId, parentId)
                && sysResService.listSelfAndAncestorsBySysResId(resourceId).stream().noneMatch(row -> rootId.equals(row.getParentId()))) {
            return R.fail(ResultCode.INVALID_HIERARCHY, "不允许跨资源树移动");
        }

        boolean button = sysRes.getSysResType() == SysResTypeEnum.BUTTON;
        if (rootId.equals(parentId)) {
            if (button) {
                return R.fail(ResultCode.INVALID_HIERARCHY, "按钮必须挂在菜单下");
            }
        } else {
            List<SysResRow> path = sysResService.listSelfAndAncestorsBySysResId(parentId);
            if (path.isEmpty() && EnumUtil.getBy(SysResTreeEnum.class, SysResTreeEnum::getId, parentId) == null) {
                return R.fail(ResultCode.RESOURCE_NOT_FOUND, "上级资源不存在");
            }
            if (path.stream().noneMatch(row -> rootId.equals(row.getParentId()))) {
                return R.fail(ResultCode.INVALID_HIERARCHY, "上级资源不属于当前资源树");
            }
            if (path.stream().anyMatch(row -> row.getSysResId().equals(resourceId))) {
                return R.fail(ResultCode.HIERARCHY_CYCLE, "不能移动到自身或下级");
            }
            SysResTypeEnum requiredParent = button ? SysResTypeEnum.MENU : SysResTypeEnum.FOLDER;
            if (path.stream().noneMatch(row -> parentId.equals(row.getSysResId()) && requiredParent == row.getSysResType())) {
                return R.fail(ResultCode.INVALID_HIERARCHY, button ? "按钮必须挂在菜单下" : "目录和菜单只能挂在根节点或目录下");
            }
        }

        return validateResourceKeys(sysRes, resourceId, tree);
    }

    private @Nullable R<String> validateResourceKeys(SysRes sysRes, @Nullable String resourceId, SysResTreeEnum tree) {
        String name = sysRes.getRouteName();
        if (tree == SysResTreeEnum.SYS_RES_WEB_ROOT) {
            String path = sysRes.getRoutePath();
            String component = sysRes.getComponent();
            if ("SuperAdminOps".equals(name) || "SysRes".equals(name) || "SysDict".equals(name)
                    || path != null && path.matches("(?i)/?ops(/.*)?")
                    || component != null && component.matches("(?i)/(rights/sys-res|basedata/sys-dict)(/.*)?")) {
                return R.fail(ResultCode.RESOURCE_PROTECTED, "超管运维入口由前端静态路由维护");
            }
        }
        if (name != null && sysResService.existsByRootIdAndRouteName(tree.getId(), name, resourceId)) {
            return R.fail(ResultCode.DUPLICATE_RECORD, "当前资源树已存在该路由名称");
        }
        String permission = sysRes.getPermission();
        if (permission != null && sysResService.existsByPermission(permission, resourceId)) {
            return R.fail(ResultCode.DUPLICATE_RECORD, "权限码已被占用（含已删除资源）");
        }
        return null;
    }

    private void mergeRouteMeta(SysRes sysRes, @Nullable SysResRouteMeta settings) {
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

    @Override
    @Transactional
    public R<Boolean> doEnabledById(SysResEnabledParam param) {
        SysRes sysRes = sysResService.getOptById(param.getSysResId()).orElse(null);
        if (sysRes == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        if (!sysResService.updateEnabledById(sysRes, param.getEnabled())) {
            return R.fail(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(param.getEnabled());
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Void> doDeleteById(String sysResId) {
        if (sysResService.existsByParentId(sysResId)) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "请先移动或删除下级资源");
        }
        if (sysResService.existsRoleAuthBySysResId(sysResId)) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "请先撤销该资源的角色授权");
        }
        if (!sysResService.deleteById(sysResId)) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<SysResImportResult> doImport(SysResImportParam param) {
        ImportCheck check = new ImportCheck(param);
        SysResImportResult result = check.inspect();
        if (result.getConflicts() > 0) {
            return R.<SysResImportResult>fail(ResultCode.IMPORT_VALIDATION_FAILED, "资源配置存在冲突，本次未导入任何资源")
                    .setData(result);
        }
        for (PendingResource pending : check.pendingResources) {
            SysRes sysRes = pending.getSysRes();
            SysRes parent = pending.getParent();
            sysRes.setParentId(parent == null ? param.getTreeCode().getId() : parent.getSysResId());
            if (!sysResService.save(sysRes)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "资源导入写入失败");
            }
        }
        return R.ok(result);
    }

    // 按父节点在前的顺序收集新增项。校验全部通过后写入，父级主键由已保存的实体提供。
    @Value
    private static class PendingResource {

        SysRes sysRes;

        @Nullable
        SysRes parent;
    }

    private final class ImportCheck {
        private final SysResImportParam param;
        private final SysResTreeEnum tree;
        private final List<String> routeNames = new ArrayList<>();
        private final List<Integer> routeItemIndexes = new ArrayList<>();
        private final Set<String> permissions = new HashSet<>();
        private final List<SysResImportItem> items = new ArrayList<>();
        private final List<PendingResource> pendingResources = new ArrayList<>();

        private ImportCheck(SysResImportParam param) {
            this.param = param;
            tree = param.getTreeCode();
        }

        private SysResImportResult inspect() {
            SysResTree current = sysResService.getTreeByRootId(tree.getId());
            inspectChildren(param.getChildren(), current.getChildren(), "", null);
            // 按数据库排序规则检查文件内的路由名称。按钮等无路由节点不参与排序，需映射回原明细。
            for (int index : sysResService.listDuplicateRouteNameIndexes(routeNames)) {
                int itemIndex = routeItemIndexes.get(index);
                SysResImportItem item = items.get(itemIndex);
                items.set(itemIndex, new SysResImportItem(item.getPath(), item.getSysResType(),
                        SysResImportActionEnum.CONFLICT, "文件中路由名称重复"));
            }
            List<SysResImportItem> conflicts = items.stream()
                    .filter(item -> item.getAction() == SysResImportActionEnum.CONFLICT).toList();
            if (!conflicts.isEmpty()) {
                return new SysResImportResult(0, 0, conflicts.size(), conflicts);
            }
            int created = pendingResources.size();
            return new SysResImportResult(created, items.size() - created, 0, items);
        }

        private void inspectChildren(List<JsonNode> nodes, List<SysResNode> siblings, String prefix, @Nullable SysRes parent) {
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
                SysResNode match = siblings.stream().filter(row -> type == SysResTypeEnum.BUTTON
                        ? node.getPermission() != null && node.getPermission().equals(row.getPermission())
                        : node.getRouteName() != null && node.getRouteName().equals(row.getRouteName()))
                        .findFirst().orElse(null);
                SysResTypeEnum parentType = parent == null ? SysResTypeEnum.FOLDER : parent.getSysResType();
                String problem = inspectNode(node, sysRes, match, siblings, parentType);
                if (problem != null) {
                    items.add(new SysResImportItem(path, type, SysResImportActionEnum.CONFLICT, problem));
                } else {
                    if (node.getRouteName() != null) {
                        routeNames.add(node.getRouteName());
                        routeItemIndexes.add(items.size());
                    }
                    mergeRouteMeta(sysRes, node.getRouteMeta());
                    if (match == null) {
                        pendingResources.add(new PendingResource(sysRes, parent));
                        items.add(new SysResImportItem(path, type, SysResImportActionEnum.CREATE, null));
                    } else {
                        SysRes saved = sysResService.getOptById(match.getSysResId()).orElseThrow();
                        items.add(new SysResImportItem(path, type, SysResImportActionEnum.SKIP,
                                differences(saved, sysRes)));
                        sysRes = saved;
                    }
                }
                if (node.getChildren() != null) {
                    inspectChildren(node.getChildren(), match == null ? List.of() : match.getChildren(), path + " / ", sysRes);
                }
            }
        }

        private @Nullable String inspectNode(SysResImportNode node, SysRes sysRes, @Nullable SysResNode match,
                                             List<SysResNode> siblings, SysResTypeEnum parentType) {
            var issues = validator.validate(node);
            if (!issues.isEmpty()) {
                var issue = issues.iterator().next();
                return issue.getPropertyPath() + " " + issue.getMessage();
            }
            ValidationError error = SysResValidator.validateFields(tree, sysRes, node.getRouteMeta());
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
                if (match == null && siblings.stream().anyMatch(row -> row.getSysResType() == SysResTypeEnum.FOLDER
                        && row.getRouteName() == null && node.getSysResName().equals(row.getSysResName()))) {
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
            R<String> conflict = validateResourceKeys(sysRes, match == null ? null : match.getSysResId(), tree);
            return conflict == null ? null : conflict.getMessage();
        }

        private String differences(SysRes saved, SysRes expected) {
            var before = jsonMapper.readTree(jsonMapper.writeValueAsString(sysResConvert.toDetail(saved, false)));
            var after = jsonMapper.readTree(jsonMapper.writeValueAsString(sysResConvert.toDetail(expected, false)));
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
