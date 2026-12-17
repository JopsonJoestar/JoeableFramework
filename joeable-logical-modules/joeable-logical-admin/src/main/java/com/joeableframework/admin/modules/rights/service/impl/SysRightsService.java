package com.joeableframework.admin.modules.rights.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.rights.domain.entity.SysRights;
import com.joeableframework.admin.modules.rights.mapper.SysRightsMapper;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class SysRightsService extends CrudService<SysRightsMapper, SysRights> implements ISysRightsService {

    @Override
    public boolean hasAdministratorIdentity(String userId) {
        return getBaseMapper().hasAdministratorIdentity(userId);
    }

    @Override
    public List<String> lockActiveAdministratorUserIds() {
        return getBaseMapper().lockActiveAdministratorUserIds();
    }

    @Override
    public List<SysRightsDetail> listBySysUserId(String sysUserId) {
        return getBaseMapper().listBySysUserId(sysUserId);
    }

    @Override
    public Optional<SysRightsDetail> getBySysUserIdAndSysRightsId(String sysUserId, String sysRightsId) {
        return getBaseMapper().getBySysUserIdAndSysRightsId(sysUserId, sysRightsId);
    }

    @Override
    public List<SysRights> listAssignmentsBySysUserId(String sysUserId) {
        return list(Wrappers.<SysRights>lambdaQuery().eq(SysRights::getSysUserId, sysUserId)
                .orderByAsc(SysRights::getCreateTime, SysRights::getSysRightsId));
    }

    @Override
    public boolean existsByLogicalKey(String sysUserId, String sysOrgId, String sysRoleId) {
        return exists(Wrappers.<SysRights>lambdaQuery()
                .eq(SysRights::getSysUserId, sysUserId)
                .eq(SysRights::getSysOrgId, sysOrgId)
                .eq(SysRights::getSysRoleId, sysRoleId));
    }

    @Override
    public boolean existsBySysOrgId(String sysOrgId) {
        return exists(Wrappers.<SysRights>lambdaQuery().eq(SysRights::getSysOrgId, sysOrgId));
    }

    @Override
    public boolean existsBySysRoleId(String sysRoleId) {
        return exists(Wrappers.<SysRights>lambdaQuery().eq(SysRights::getSysRoleId, sysRoleId));
    }

    @Override
    public boolean updateEnabledById(SysRights sysRights, Boolean enabled) {
        return updateFieldsById(sysRights, fields -> fields.set(SysRights::getEnabled, enabled));
    }
}
