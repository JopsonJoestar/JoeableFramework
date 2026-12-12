package com.joeableframework.admin.modules.rights.service;

import com.joeableframework.admin.modules.rights.domain.entity.SysRightsExtra;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Set;

public interface ISysRightsExtraService extends ICrudService<SysRightsExtra> {

    Set<String> listOrgCodesBySysRightsId(String sysRightsId);
}
