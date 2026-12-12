package com.joeableframework.admin.modules.rights.service.impl;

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
    public List<SysRightsDetail> listBySysUserId(String sysUserId) {
        return getBaseMapper().listBySysUserId(sysUserId);
    }

    @Override
    public Optional<SysRightsDetail> getBySysUserIdAndSysRightsId(String sysUserId, String sysRightsId) {
        return getBaseMapper().getBySysUserIdAndSysRightsId(sysUserId, sysRightsId);
    }
}
