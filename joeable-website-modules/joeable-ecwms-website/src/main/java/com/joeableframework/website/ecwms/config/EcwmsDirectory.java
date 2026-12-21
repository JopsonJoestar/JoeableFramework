package com.joeableframework.website.ecwms.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysUserDisplay;
import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import com.joeableframework.admin.modules.rights.organization.SysOrgReference;
import com.joeableframework.admin.modules.rights.service.ISysOrgService;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.ecwms.modules.basedata.directory.BusinessDirectory;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.OrgOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class EcwmsDirectory implements BusinessDirectory {

    private final ISysOrgService sysOrgService;
    private final ISysUserService sysUserService;

    public EcwmsDirectory(ISysOrgService sysOrgService, ISysUserService sysUserService) {
        this.sysOrgService = sysOrgService;
        this.sysUserService = sysUserService;
    }

    @Bean
    SysOrgReference ecwmsOrgReference(ICustomerService customerService, IWarehouseService warehouseService) {
        return (id, code) -> customerService.exists(Wrappers.<Customer>lambdaQuery().eq(Customer::getSysOrgCode, code))
                || warehouseService.exists(Wrappers.<Warehouse>lambdaQuery().eq(Warehouse::getSysOrgId, id));
    }

    @Override
    public Optional<String> getEnabledOrgCode(String sysOrgId) {
        // 客户和仓库建档期间保留组织的共享锁，避免删除检查与新增引用交错。
        return sysOrgService.getOneOpt(Wrappers.<SysOrg>lambdaQuery().select(SysOrg::getSysOrgCode)
                .eq(SysOrg::getSysOrgId, sysOrgId).eq(SysOrg::getEnabled, true)
                .last("FOR SHARE")).map(SysOrg::getSysOrgCode);
    }

    @Override
    public List<OrgOption> listOrganizations() {
        return sysOrgService.listAssignmentOptions(null).stream().map(org -> new OrgOption(
                org.getSysOrgId(), org.getSysOrgCode(), org.getSysOrgName(), org.getEnabled())).toList();
    }

    @Override
    public Map<String, String> listUserNames(Collection<String> userIds) {
        return sysUserService.listDisplayByIds(userIds).stream().collect(
                Collectors.toMap(SysUserDisplay::getSysUserId, SysUserDisplay::getSysUserName));
    }
}
