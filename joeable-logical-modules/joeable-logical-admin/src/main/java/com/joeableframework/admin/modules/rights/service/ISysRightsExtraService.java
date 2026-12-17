package com.joeableframework.admin.modules.rights.service;

import com.joeableframework.admin.modules.rights.domain.entity.SysRightsExtra;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;
import java.util.Set;

public interface ISysRightsExtraService extends ICrudService<SysRightsExtra> {

    Set<String> listOrgCodesBySysRightsId(String sysRightsId);

    List<SysRightsExtra> listBySysRightsIds(List<String> sysRightsIds);

    boolean existsBySysOrgId(String sysOrgId);

    void deleteBySysOrgId(String sysOrgId);
}
