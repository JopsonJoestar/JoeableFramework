package com.joeableframework.ecwms.modules.basedata.directory;

import com.joeableframework.ecwms.modules.basedata.domain.dto.result.OrgOption;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Website 提供组织目录及审计人员显示名，业务模块独立于权限管理实现。 */
public interface BusinessDirectory {

    List<OrgOption> listOrganizations();

    Optional<String> getEnabledOrgCode(String sysOrgId);

    Map<String, String> listUserNames(Collection<String> userIds);
}
