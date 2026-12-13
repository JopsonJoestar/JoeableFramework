package com.joeableframework.admin.modules.rights.service.impl;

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
    public List<SysOrg> listOrdered() {
        return list(Wrappers.<SysOrg>lambdaQuery().orderByAsc(SysOrg::getSortNo, SysOrg::getSysOrgId));
    }

    @Override
    public @Nullable String getMaxSysOrgCodeByParentId(@Nullable String parentId) {
        return getBaseMapper().getMaxSysOrgCodeByParentId(parentId);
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
