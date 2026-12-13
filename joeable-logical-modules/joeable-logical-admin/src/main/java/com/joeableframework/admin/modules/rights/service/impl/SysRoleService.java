package com.joeableframework.admin.modules.rights.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import com.joeableframework.admin.modules.rights.mapper.SysRoleMapper;
import com.joeableframework.admin.modules.rights.service.ISysRoleService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SysRoleService extends CrudService<SysRoleMapper, SysRole> implements ISysRoleService {

    @Override
    public List<SysRole> listOrdered() {
        return list(Wrappers.<SysRole>lambdaQuery().orderByAsc(SysRole::getSortNo, SysRole::getSysRoleId));
    }

    @Override
    public boolean existsBySysRoleId(String sysRoleId) {
        return exists(Wrappers.<SysRole>lambdaQuery().eq(SysRole::getSysRoleId, sysRoleId));
    }

    @Override
    public boolean existsBySysRoleCode(String sysRoleCode) {
        return getBaseMapper().existsBySysRoleCode(sysRoleCode);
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
