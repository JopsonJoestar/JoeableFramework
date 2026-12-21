package com.joeableframework.ecwms.modules.basedata.access;

import cn.hutool.core.util.EnumUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.datascope.authorization.DataScopeEnum;
import com.joeableframework.datascope.authorization.SysOrgCodePath;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.modules.basedata.directory.BusinessDirectory;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.OrgOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRole;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WarehouseEntruster;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRoleService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseEntrusterService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.security.constant.SecurityConstant;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class DataAccessScope {

    private final BusinessDirectory businessDirectory;
    private final ICustomerService customerService;
    private final ICustomerRoleService customerRoleService;
    private final IWarehouseService warehouseService;
    private final IWarehouseEntrusterService warehouseEntrusterService;

    public boolean hasPermission(String permission) {
        var loginUser = SecurityUtil.requireLoginUser();
        return SecurityConstant.ADMINISTRATOR.equals(loginUser.getSysRoleCode())
                || loginUser.getPermissions().contains(permission);
    }

    public List<OrgOption> listOrganizations() {
        var loginUser = SecurityUtil.requireLoginUser();
        return businessDirectory.listOrganizations().stream()
                .filter(org -> visible(loginUser, org.getSysOrgCode(), loginUser.getSysUserId()))
                .toList();
    }

    public String requireOrgCode(String sysOrgId) {
        var loginUser = SecurityUtil.requireLoginUser();
        return businessDirectory.getEnabledOrgCode(sysOrgId)
                .filter(code -> visible(loginUser, code, loginUser.getSysUserId()))
                .orElseThrow(() -> new BusinessException(ResultCode.FORBIDDEN, "组织不可用或超出当前数据范围"));
    }

    public String getOrgId(String sysOrgCode) {
        return listOrganizations().stream().filter(org -> org.getSysOrgCode().equals(sysOrgCode))
                .map(OrgOption::getSysOrgId).findFirst().orElse(null);
    }

    public void requireVisible(String sysOrgCode, String createId) {
        if (!visible(SecurityUtil.requireLoginUser(), sysOrgCode, createId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "超出当前组织或人员的数据范围");
        }
    }

    // 单行写入与 @DataScope(selfWithinOrg = true) 的主表过滤保持一致，额外组织按编码精确授权。
    public static boolean visible(LoginUserDetails loginUser, String sysOrgCode, String createId) {
        var scope = EnumUtil.getBy(DataScopeEnum.class, DataScopeEnum::getCode, loginUser.getDataScopeCode());
        if (scope == null || !SysOrgCodePath.isValid(sysOrgCode)) {
            return false;
        }
        String current = loginUser.getSysOrgCode();
        if (scope == DataScopeEnum.ALL) {
            return true;
        }
        if (!SysOrgCodePath.isValid(current)) {
            return false;
        }
        return loginUser.getSysOrgCodes().contains(sysOrgCode) || switch (scope) {
            case SELF -> current.equals(sysOrgCode) && loginUser.getSysUserId().equals(createId);
            case DEPARTMENT -> current.equals(sysOrgCode);
            case SUBTREE -> sysOrgCode.startsWith(current);
            case ALL -> true;
        };
    }

    public void requireEntruster(String customerId) {
        requireEntruster(customerService.getOptById(customerId)
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择有效的委托人")));
    }

    public void requireEntruster(Customer customer) {
        requireVisible(customer.getSysOrgCode(), customer.getCreateId());
        requireActiveEntruster(customer);
    }

    private void requireActiveEntruster(Customer customer) {
        if (!Boolean.TRUE.equals(customer.getEnabled()) || !customerRoleService.exists(Wrappers.<CustomerRole>lambdaQuery()
                .eq(CustomerRole::getCustomerId, customer.getCustomerId())
                .eq(CustomerRole::getCustomerType, CustomerTypeEnum.ENTRUSTER))) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择有效的委托人");
        }
    }

    public Warehouse visibleWarehouse(String warehouseId) {
        var warehouse = warehouseService.getOptById(warehouseId)
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择有效的仓库"));
        requireVisible(warehouse.getSysOrgCode(), warehouse.getCreateId());
        return warehouse;
    }

    public Warehouse requireWarehouse(String warehouseId) {
        var warehouse = visibleWarehouse(warehouseId);
        if (!Boolean.TRUE.equals(warehouse.getEnabled())) {
            throw new BusinessException(ResultCode.RESOURCE_DISABLED, "仓库已停用");
        }
        return warehouse;
    }

    public void requireService(String warehouseId, String entrusterId) {
        requireWarehouse(warehouseId);
        if (!warehouseEntrusterService.exists(Wrappers.<WarehouseEntruster>lambdaQuery()
                .eq(WarehouseEntruster::getWarehouseId, warehouseId)
                .eq(WarehouseEntruster::getEntrusterId, entrusterId)
                .eq(WarehouseEntruster::getEnabled, true))) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仓库未启用该委托人的服务关系");
        }
        requireActiveEntruster(customerService.getOptById(entrusterId)
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择有效的委托人")));
    }
}
