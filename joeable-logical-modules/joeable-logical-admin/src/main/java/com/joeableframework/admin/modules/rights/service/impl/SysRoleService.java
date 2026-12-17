package com.joeableframework.admin.modules.rights.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import com.joeableframework.admin.modules.rights.mapper.SysRoleMapper;
import com.joeableframework.admin.modules.rights.service.ISysRoleService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SysRoleService extends CrudService<SysRoleMapper, SysRole> implements ISysRoleService {

    @Override
    public List<SysRole> listOrdered(@Nullable String codePrefix) {
        return list(orderedQuery(codePrefix));
    }

    @Override
    public List<SysRole> listAssignmentOptions(@Nullable String codePrefix) {
        return list(orderedQuery(codePrefix)
                .select(SysRole::getSysRoleId, SysRole::getParentId, SysRole::getSysRoleCode,
                        SysRole::getSysRoleName, SysRole::getSortNo, SysRole::getEnabled));
    }

    private static LambdaQueryWrapper<SysRole> orderedQuery(@Nullable String codePrefix) {
        return Wrappers.<SysRole>lambdaQuery()
                .likeRight(codePrefix != null, SysRole::getSysRoleCode, codePrefix)
                .orderByAsc(SysRole::getSortNo, SysRole::getSysRoleId);
    }

    @Override
    public List<SysRole> listSelfAndChildren(String roleId) {
        return list(Wrappers.<SysRole>lambdaQuery()
                .and(q -> q.eq(SysRole::getSysRoleId, roleId).or().eq(SysRole::getParentId, roleId))
                .orderByAsc(SysRole::getSortNo, SysRole::getSysRoleId));
    }

    @Override
    public @Nullable String getMaxSysRoleCodeByParentId(String parentId) {
        return getBaseMapper().getMaxSysRoleCodeByParentId(parentId);
    }

    @Override
    public List<String> listActiveCodesByParentId(String parentId) {
        return getBaseMapper().selectObjs(Wrappers.<SysRole>lambdaQuery()
                .select(SysRole::getSysRoleCode)
                .eq(SysRole::getParentId, parentId));
    }

    @Override
    public boolean existsByParentId(String parentId) {
        return exists(Wrappers.<SysRole>lambdaQuery().eq(SysRole::getParentId, parentId));
    }

    @Override
    public boolean updateEnabledById(SysRole sysRole, Boolean enabled) {
        return updateFieldsById(sysRole, fields -> fields.set(SysRole::getEnabled, enabled));
    }
}
