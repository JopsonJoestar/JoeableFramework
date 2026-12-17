package com.joeableframework.admin.modules.rights.service;

import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.rights.domain.entity.SysRights;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;
import java.util.Optional;

public interface ISysRightsService extends ICrudService<SysRights> {

    boolean hasAdministratorIdentity(String userId);

    List<String> lockActiveAdministratorUserIds();

    List<SysRightsDetail> listBySysUserId(String sysUserId);

    Optional<SysRightsDetail> getBySysUserIdAndSysRightsId(String sysUserId, String sysRightsId);

    List<SysRights> listAssignmentsBySysUserId(String sysUserId);

    boolean existsByLogicalKey(String sysUserId, String sysOrgId, String sysRoleId);

    boolean existsBySysOrgId(String sysOrgId);

    boolean existsBySysRoleId(String sysRoleId);

    boolean updateEnabledById(SysRights sysRights, Boolean enabled);
}
