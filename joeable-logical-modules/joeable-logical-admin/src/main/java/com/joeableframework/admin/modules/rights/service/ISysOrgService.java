package com.joeableframework.admin.modules.rights.service;

import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import com.joeableframework.mybatisplus.service.ICrudService;
import org.jspecify.annotations.Nullable;

import java.util.List;

public interface ISysOrgService extends ICrudService<SysOrg> {

    List<SysOrg> listOrdered(@Nullable String codePrefix);

    /** 身份授权与回显共用，包含停用项，不读取备注和审计信息。 */
    List<SysOrg> listAssignmentOptions(@Nullable String codePrefix);

    @Nullable String getMaxSysOrgCodeByParentId(String parentId);

    /** 查询同级未删除组织的编码，停用组织仍占用序号。 */
    List<String> listActiveCodesByParentId(String parentId);

    boolean existsByParentId(String parentId);

    boolean updateEnabledById(SysOrg sysOrg, Boolean enabled);
}
