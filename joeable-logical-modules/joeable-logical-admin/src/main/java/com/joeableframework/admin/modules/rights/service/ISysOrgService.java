package com.joeableframework.admin.modules.rights.service;

import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import com.joeableframework.mybatisplus.service.ICrudService;
import org.jspecify.annotations.Nullable;

import java.util.List;

public interface ISysOrgService extends ICrudService<SysOrg> {

    List<SysOrg> listOrdered();

    @Nullable String getMaxSysOrgCodeByParentId(@Nullable String parentId);

    boolean existsByParentId(String parentId);

    boolean updateEnabledById(SysOrg sysOrg, Boolean enabled);
}
