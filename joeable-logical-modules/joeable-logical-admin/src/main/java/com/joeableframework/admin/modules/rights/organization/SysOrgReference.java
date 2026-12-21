package com.joeableframework.admin.modules.rights.organization;

/** 由接入应用检查业务引用，组织删除前包含已停用的资料。 */
@FunctionalInterface
public interface SysOrgReference {

    boolean existsByOrganization(String sysOrgId, String sysOrgCode);
}
