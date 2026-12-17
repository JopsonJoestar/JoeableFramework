package com.joeableframework.admin.modules.rights.facade.impl;

import cn.hutool.core.util.EnumUtil;
import com.joeableframework.admin.common.enums.AdminUniqueKeyEnum;
import com.joeableframework.admin.common.enums.SysResImportActionEnum;
import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.common.enums.SysResTypeEnum;
import com.joeableframework.admin.modules.rights.convert.SysResConvert;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResCreateParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResEnabledParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResImportParam;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResRouteMeta;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysResUpdateParam;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResDetail;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResImportItem;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResImportResult;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResManageTree;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResRow;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import com.joeableframework.admin.modules.rights.facade.ISysResFacade;
import com.joeableframework.admin.modules.rights.importer.SysResImportPlanner;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.admin.modules.rights.service.ISysRoleAuthService;
import com.joeableframework.admin.modules.rights.validation.SysResValidator;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.domain.result.ValidationError;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.exception.InvalidArgumentException;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;

@Service
@RequiredArgsConstructor
public class SysResFacade implements ISysResFacade {

    private final ISysResService sysResService;
    private final ISysRoleAuthService sysRoleAuthService;
    private final SysResConvert sysResConvert;
    private final JsonMapper jsonMapper;
    private final SysResValidator sysResValidator;
    private final SysResImportPlanner sysResImportPlanner;

    @Override
    public SysResManageTree doGetTree(SysResTreeEnum treeCode) {
        return sysResService.getManageTreeByRootId(treeCode.getId());
    }

    @Override
    public @Nullable SysResDetail doGetById(String sysResId) {
        return sysResService.getOptById(sysResId)
                .map(sysResConvert::toDetail)
                .orElse(null);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doCreate(SysResCreateParam param) {
        SysRes sysRes = sysResConvert.toEntity(param);
        sysRes.setSysAppId(param.getTreeCode().getId());
        R<String> conflict = validatePlacementAndKeys(sysRes, param.getTreeCode(), param.getRouteMeta());
        if (conflict != null) {
            return conflict;
        }
        sysResConvert.mergeRouteMeta(sysRes, param.getRouteMeta(), jsonMapper);
        if (!writeResource(() -> sysResService.save(sysRes))) {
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
                && sysRoleAuthService.existsBySysResId(sysRes.getSysResId())) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "请先撤销角色授权再修改权限码");
        }
        if (!param.getTreeCode().getId().equals(sysRes.getSysAppId())) {
            return R.fail(ResultCode.INVALID_HIERARCHY, "不允许跨资源树移动");
        }
        sysResConvert.toEntity(param, sysRes);
        R<String> conflict = validatePlacementAndKeys(sysRes, param.getTreeCode(), param.getRouteMeta());
        if (conflict != null) {
            return conflict;
        }
        sysResConvert.mergeRouteMeta(sysRes, param.getRouteMeta(), jsonMapper);
        if (!writeResource(() -> sysResService.updateById(sysRes))) {
            return R.fail(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(sysRes.getSysResId());
    }

    private static boolean writeResource(BooleanSupplier write) {
        try {
            return write.getAsBoolean();
        } catch (DuplicateKeyException failure) {
            throw new BusinessException(ResultCode.DUPLICATE_RECORD, conflictMessage(failure));
        }
    }

    private static String conflictMessage(DuplicateKeyException failure) {
        if (AdminUniqueKeyEnum.RES_ROUTE_NAME.matches(failure)) {
            return AdminUniqueKeyEnum.RES_ROUTE_NAME.getMessage();
        }
        if (AdminUniqueKeyEnum.RES_PERMISSION.matches(failure)) {
            return AdminUniqueKeyEnum.RES_PERMISSION.getMessage();
        }
        throw failure;
    }

    private @Nullable R<String> validatePlacementAndKeys(SysRes sysRes, SysResTreeEnum tree,
                                                          @Nullable SysResRouteMeta routeMeta) {
        ValidationError error = sysResValidator.validateFields(tree, sysRes, routeMeta);
        if (error != null) {
            throw new InvalidArgumentException(error);
        }
        String rootId = tree.getId();
        String parentId = sysRes.getParentId();
        String resourceId = sysRes.getSysResId();

        String parentPath = "";
        boolean button = sysRes.getSysResType() == SysResTypeEnum.BUTTON;
        if (rootId.equals(parentId)) {
            if (button) {
                return R.fail(ResultCode.INVALID_HIERARCHY, "按钮必须挂在菜单下");
            }
        } else {
            List<SysResRow> path = sysResService.listSelfAndParentBySysResId(parentId);
            if (path.isEmpty() && EnumUtil.getBy(SysResTreeEnum.class, SysResTreeEnum::getId, parentId) == null) {
                return R.fail(ResultCode.RESOURCE_NOT_FOUND, "上级资源不存在");
            }
            if (path.stream().noneMatch(row -> rootId.equals(row.getSysAppId()) && rootId.equals(row.getParentId()))) {
                return R.fail(ResultCode.INVALID_HIERARCHY, "上级资源不属于当前资源树");
            }
            if (path.stream().anyMatch(row -> row.getSysResId().equalsIgnoreCase(resourceId))) {
                return R.fail(ResultCode.HIERARCHY_CYCLE, "不能移动到自身或下级");
            }
            SysResTypeEnum requiredParent = button ? SysResTypeEnum.MENU : SysResTypeEnum.FOLDER;
            if (path.stream().noneMatch(row -> parentId.equals(row.getSysResId()) && requiredParent == row.getSysResType())) {
                return R.fail(ResultCode.INVALID_HIERARCHY, button ? "按钮必须挂在菜单下" : "目录和菜单只能挂在根节点或目录下");
            }
            String routePath = sysRes.getRoutePath();
            if (tree == SysResTreeEnum.SYS_RES_WEB_TREE && routePath != null && !routePath.startsWith("/")) {
                // 递归查询没有约定返回顺序，按父子关系从根目录拼接，绝对路径重新起算。
                var children = new TreeMap<String, SysResRow>(String.CASE_INSENSITIVE_ORDER);
                path.forEach(row -> children.put(row.getParentId(), row));
                var ancestor = children.remove(rootId);
                while (ancestor != null) {
                    parentPath = SysResValidator.resolveRoutePath(parentPath, ancestor.getRoutePath());
                    ancestor = children.remove(ancestor.getSysResId());
                }
            }
        }

        var conflict = sysResValidator.validateResourceKeys(sysRes, resourceId, tree, parentPath);
        return conflict == null ? null : R.fail(conflict.getResultCode(), conflict.getMessage());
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
        if (sysRoleAuthService.existsBySysResId(sysResId)) {
            if (!sysResService.existsBySysResId(sysResId)) {
                return R.fail(ResultCode.RESOURCE_NOT_FOUND);
            }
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
        var plan = sysResImportPlanner.plan(param);
        var result = plan.getResult();
        if (result.getConflicts() > 0) {
            return importConflict(result);
        }
        for (var pending : plan.getPendingResources()) {
            SysRes sysRes = pending.getSysRes();
            SysRes parent = pending.getParent();
            sysRes.setSysAppId(param.getTreeCode().getId());
            sysRes.setParentId(parent == null ? sysRes.getSysAppId() : parent.getSysResId());
            try {
                if (!sysResService.save(sysRes)) {
                    throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "资源导入写入失败");
                }
            } catch (DuplicateKeyException failure) {
                String message = conflictMessage(failure);
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                var conflict = new SysResImportItem(pending.getPath(), sysRes.getSysResType(),
                        SysResImportActionEnum.CONFLICT, message);
                return importConflict(new SysResImportResult(0, 0, 1, List.of(conflict)));
            }
        }
        return R.ok(result);
    }

    private R<SysResImportResult> importConflict(SysResImportResult result) {
        return R.<SysResImportResult>fail(ResultCode.IMPORT_VALIDATION_FAILED, "资源配置存在冲突，本次未导入任何资源")
                .setData(result);
    }
}
