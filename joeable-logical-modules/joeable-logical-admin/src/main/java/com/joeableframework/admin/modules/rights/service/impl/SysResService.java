package com.joeableframework.admin.modules.rights.service.impl;

import com.joeableframework.admin.common.enums.SysResTreeEnum;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import com.joeableframework.admin.modules.rights.mapper.SysResMapper;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.mybatisplus.service.CrudService;
import com.joeableframework.security.constant.SecurityConstant;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class SysResService extends CrudService<SysResMapper, SysRes> implements ISysResService {

    @Override
    public Set<String> listPermissionsBySysRoleId(String sysRoleId, String sysRoleCode) {
        return getBaseMapper().listPermissionsBySysRoleId(sysRoleId, SecurityConstant.ADMINISTRATOR.equals(sysRoleCode),
                SysResTreeEnum.WEBSITE.getId(), SysResTreeEnum.PDA.getId());
    }
}
