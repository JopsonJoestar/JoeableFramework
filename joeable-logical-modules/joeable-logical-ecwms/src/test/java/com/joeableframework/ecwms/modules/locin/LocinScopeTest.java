package com.joeableframework.ecwms.modules.locin;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRoleService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseEntrusterService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobGuard;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobService;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LocinScopeTest {

    private final ILocinJobService locinJobService = mock(ILocinJobService.class);
    private final IWarehouseService warehouseService = mock(IWarehouseService.class);
    private final IWarehouseEntrusterService warehouseEntrusterService = mock(IWarehouseEntrusterService.class);
    private final ICustomerRoleService customerRoleService = mock(ICustomerRoleService.class);
    private final ICustomerService customerService = mock(ICustomerService.class);
    private final DataAccessScope dataAccessScope = new DataAccessScope(null, customerService,
            customerRoleService, warehouseService, warehouseEntrusterService);
    private final LocinJobGuard locinJobGuard = new LocinJobGuard(dataAccessScope, warehouseService, null,
            locinJobService, null, customerRoleService, customerService);

    private LoginUserDetails operator(String orgCode) {
        return LoginUserDetails.forSession("operator", "qa", "作业员", "identity", "org", orgCode, "本部门",
                Set.of(), "role", "002", "库管", Set.of("Ecwms:Pda:Locin:ScanJob"), "2");
    }

    private LocinJob job() {
        var job = new LocinJob();
        job.setWarehouseId("warehouse");
        job.setEntrusterId("client");
        job.setSysOrgCode("001004");
        job.setCreateId("planner");
        when(locinJobService.getOptById("job")).thenReturn(Optional.of(job));
        return job;
    }

    @Test
    void clientOrganizationCannotAccessWarehouseJobById() {
        job();
        try (var security = mockStatic(SecurityUtil.class)) {
            security.when(SecurityUtil::requireLoginUser).thenReturn(operator("001003"));
            assertThatThrownBy(() -> locinJobGuard.lockJob("job")).isInstanceOf(BusinessException.class);
            verifyNoInteractions(warehouseService, warehouseEntrusterService, customerService);
        }
    }

    @Test
    void warehouseOperatorCanWorkOnlyWhileBoundAndCannotMaintainClient() {
        var job = job();
        var warehouse = new Warehouse();
        warehouse.setSysOrgCode("001004");
        warehouse.setEnabled(true);
        var customer = new Customer();
        customer.setSysOrgCode("001003");
        customer.setEnabled(true);
        when(warehouseService.getOptById("warehouse")).thenReturn(Optional.of(warehouse));
        when(warehouseEntrusterService.exists(any())).thenReturn(true, false);
        when(customerService.getOptById("client")).thenReturn(Optional.of(customer));
        when(customerRoleService.exists(any())).thenReturn(true);
        try (var security = mockStatic(SecurityUtil.class)) {
            security.when(SecurityUtil::requireLoginUser).thenReturn(operator("001004"));
            assertThat(locinJobGuard.requireJob("job")).isSameAs(job);
            assertThat(dataAccessScope.hasPermission("Ecwms:Pda:Locin:ScanJob")).isTrue();
            assertThat(dataAccessScope.hasPermission("Ecwms:Pda:Locin:Receive")).isFalse();
            assertThatThrownBy(() -> dataAccessScope.requireVisible(customer.getSysOrgCode(), "creator"))
                    .isInstanceOf(BusinessException.class);
            assertThatThrownBy(() -> locinJobGuard.requireJob("job")).isInstanceOf(BusinessException.class);
        }
    }
}
