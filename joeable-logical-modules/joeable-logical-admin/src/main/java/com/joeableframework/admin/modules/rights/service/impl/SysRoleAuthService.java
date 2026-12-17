package com.joeableframework.admin.modules.rights.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.rights.domain.entity.SysRoleAuth;
import com.joeableframework.admin.modules.rights.mapper.SysRoleAuthMapper;
import com.joeableframework.admin.modules.rights.service.ISysRoleAuthService;
import com.joeableframework.datascope.authorization.SysOrgCodePath;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
public class SysRoleAuthService extends CrudService<SysRoleAuthMapper, SysRoleAuth> implements ISysRoleAuthService {

    @Override
    public List<SysRoleAuth> listBySysRoleId(String sysRoleId) {
        return list(Wrappers.<SysRoleAuth>lambdaQuery()
                .select(SysRoleAuth::getSysRoleAuthId, SysRoleAuth::getSysResId)
                .eq(SysRoleAuth::getSysRoleId, sysRoleId));
    }

    @Override
    public Set<String> listSysResIdsBySysRoleId(String sysRoleId) {
        var ids = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        ids.addAll(getBaseMapper().<String>selectObjs(Wrappers.<SysRoleAuth>lambdaQuery()
                .select(SysRoleAuth::getSysResId)
                .eq(SysRoleAuth::getSysRoleId, sysRoleId)
                .isNotNull(SysRoleAuth::getSysResId)));
        return ids;
    }

    @Override
    public boolean existsBySysResId(String sysResId) {
        return exists(Wrappers.<SysRoleAuth>lambdaQuery().eq(SysRoleAuth::getSysResId, sysResId));
    }

    @Override
    public boolean existsBySysRoleId(String sysRoleId) {
        return exists(Wrappers.<SysRoleAuth>lambdaQuery().eq(SysRoleAuth::getSysRoleId, sysRoleId));
    }

    @Override
    public boolean existsByParentRoleCodeAndSysResIds(String parentRoleCode, Collection<String> sysResIds) {
        int childLength = parentRoleCode.length() + SysOrgCodePath.SEGMENT_LENGTH;
        for (var batch : CollUtil.split(sysResIds, 1000)) {
            if (exists(Wrappers.<SysRoleAuth>lambdaQuery()
                    .in(SysRoleAuth::getSysResId, batch)
                    .likeRight(SysRoleAuth::getSysRoleCode, parentRoleCode)
                    .apply("CHAR_LENGTH(sys_role_code) = {0}", childLength))) {
                return true;
            }
        }
        return false;
    }
}
