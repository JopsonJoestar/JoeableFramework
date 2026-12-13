package com.joeableframework.admin.modules.rights.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.rights.domain.entity.SysRoleAuth;
import com.joeableframework.admin.modules.rights.mapper.SysRoleAuthMapper;
import com.joeableframework.admin.modules.rights.service.ISysRoleAuthService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SysRoleAuthService extends CrudService<SysRoleAuthMapper, SysRoleAuth> implements ISysRoleAuthService {

    @Override
    public List<SysRoleAuth> listBySysRoleId(String sysRoleId) {
        return list(Wrappers.<SysRoleAuth>lambdaQuery().eq(SysRoleAuth::getSysRoleId, sysRoleId));
    }

    @Override
    public boolean existsBySysRoleId(String sysRoleId) {
        return exists(Wrappers.<SysRoleAuth>lambdaQuery().eq(SysRoleAuth::getSysRoleId, sysRoleId));
    }

    @Override
    public boolean existsByParentRoleIdAndSysResId(String parentRoleId, String sysResId) {
        return getBaseMapper().existsByParentRoleIdAndSysResId(parentRoleId, sysResId);
    }
}
