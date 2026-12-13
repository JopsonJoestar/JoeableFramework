package com.joeableframework.admin.modules.rights.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.rights.domain.entity.SysRightsExtra;
import com.joeableframework.admin.modules.rights.mapper.SysRightsExtraMapper;
import com.joeableframework.admin.modules.rights.service.ISysRightsExtraService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class SysRightsExtraService extends CrudService<SysRightsExtraMapper, SysRightsExtra> implements ISysRightsExtraService {

    @Override
    public Set<String> listOrgCodesBySysRightsId(String sysRightsId) {
        return getBaseMapper().listOrgCodesBySysRightsId(sysRightsId);
    }

    @Override
    public List<SysRightsExtra> listBySysRightsIds(List<String> sysRightsIds) {
        return sysRightsIds.isEmpty() ? List.of() : list(Wrappers.<SysRightsExtra>lambdaQuery().in(SysRightsExtra::getSysRightsId, sysRightsIds));
    }

    @Override
    public boolean existsBySysOrgId(String sysOrgId) {
        return exists(Wrappers.<SysRightsExtra>lambdaQuery().eq(SysRightsExtra::getSysOrgId, sysOrgId));
    }
}
