package com.joeableframework.admin.modules.rights.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import com.joeableframework.admin.modules.rights.mapper.SysOrgMapper;
import com.joeableframework.admin.modules.rights.service.ISysOrgService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SysOrgService extends CrudService<SysOrgMapper, SysOrg> implements ISysOrgService {

    @Override
    public List<SysOrg> listOrdered(@Nullable String codePrefix) {
        return list(orderedQuery(codePrefix));
    }

    @Override
    public List<SysOrg> listAssignmentOptions(@Nullable String codePrefix) {
        return list(orderedQuery(codePrefix)
                .select(SysOrg::getSysOrgId, SysOrg::getParentId, SysOrg::getSysOrgCode,
                        SysOrg::getSysOrgName, SysOrg::getSysOrgType, SysOrg::getSortNo, SysOrg::getEnabled));
    }

    private static LambdaQueryWrapper<SysOrg> orderedQuery(@Nullable String codePrefix) {
        return Wrappers.<SysOrg>lambdaQuery()
                .likeRight(codePrefix != null, SysOrg::getSysOrgCode, codePrefix)
                .orderByAsc(SysOrg::getSortNo, SysOrg::getSysOrgId);
    }

    @Override
    public @Nullable String getMaxSysOrgCodeByParentId(String parentId) {
        return getBaseMapper().getMaxSysOrgCodeByParentId(parentId);
    }

    @Override
    public List<String> listActiveCodesByParentId(String parentId) {
        return getBaseMapper().selectObjs(Wrappers.<SysOrg>lambdaQuery()
                .select(SysOrg::getSysOrgCode)
                .eq(SysOrg::getParentId, parentId));
    }

    @Override
    public boolean existsByParentId(String parentId) {
        return exists(Wrappers.<SysOrg>lambdaQuery().eq(SysOrg::getParentId, parentId));
    }

    @Override
    public boolean updateEnabledById(SysOrg sysOrg, Boolean enabled) {
        return updateFieldsById(sysOrg, fields -> fields.set(SysOrg::getEnabled, enabled));
    }
}
