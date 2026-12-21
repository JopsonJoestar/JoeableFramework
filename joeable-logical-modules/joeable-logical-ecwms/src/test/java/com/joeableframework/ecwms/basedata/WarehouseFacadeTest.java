package com.joeableframework.ecwms.basedata;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.convert.WarehouseConvert;
import com.joeableframework.ecwms.modules.basedata.convert.WarehouseEntrusterConvert;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseEntrusterParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.facade.impl.WarehouseFacade;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IWareZoneService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseEntrusterService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WarehouseFacadeTest {

    private final IWarehouseService warehouses = mock(IWarehouseService.class);
    private final IWarehouseEntrusterService links = mock(IWarehouseEntrusterService.class);
    private final IWareZoneService zones = mock(IWareZoneService.class);
    private final ICustomerService customers = mock(ICustomerService.class);
    private final DataAccessScope access = mock(DataAccessScope.class);
    private final WarehouseFacade facade = new WarehouseFacade(warehouses, links, zones, customers, access, mock(),
            Mappers.getMapper(WarehouseConvert.class), Mappers.getMapper(WarehouseEntrusterConvert.class));

    @Test
    void selectedOrganizationIsVerifiedAndTimeZoneDefaultsToShanghai() {
        var create = new WarehouseCreateParam();
        create.setWarehouseCode("001a");
        create.setSysOrgId("org");
        when(access.requireOrgCode("org")).thenReturn("001");
        when(warehouses.save(any())).thenReturn(true);
        facade.doCreate(create);
        verify(warehouses).save(argThat(row -> "001".equals(row.getSysOrgCode()) && "001a".equals(row.getWarehouseCode())
                && "Asia/Shanghai".equals(row.getTimeZone()) && row.getEnabled()));
        create.setTimeZone("Unknown/Zone");
        assertThatThrownBy(() -> facade.doCreate(create)).isInstanceOf(BusinessException.class).hasMessageContaining("时区");
    }

    @Test
    void noBindingRightsOrNoCustomerScopeRejectsAServiceLink() {
        var create = new WarehouseCreateParam();
        create.setSysOrgId("org");
        var link = new WarehouseEntrusterParam();
        link.setEntrusterId("client");
        link.setEnabled(true);
        create.setEntrusters(List.of(link));
        when(warehouses.save(any())).thenReturn(true);
        assertThatThrownBy(() -> facade.doCreate(create)).isInstanceOf(BusinessException.class)
                .hasMessage(ResultCode.FORBIDDEN.getMessage());
        verifyNoInteractions(links, customers);
        when(access.hasPermission("Ecwms:BaseData:Warehouse:Entruster")).thenReturn(true);
        var client = new Customer();
        when(customers.getByIdForUpdate("client")).thenReturn(Optional.of(client));
        doThrow(new BusinessException(ResultCode.FORBIDDEN)).when(access).requireEntruster(client);
        assertThatThrownBy(() -> facade.doCreate(create)).isInstanceOf(BusinessException.class)
                .hasMessage(ResultCode.FORBIDDEN.getMessage());
        verify(links, never()).save(any());
    }

    @Test
    void immutableCodeAndVersionAreCheckedBeforeSavingAndOmittedLinksAreUntouched() {
        var warehouse = new Warehouse();
        warehouse.setWarehouseId("W");
        warehouse.setWarehouseCode("a01");
        warehouse.setSysOrgId("org");
        warehouse.setVersion(1L);
        when(access.visibleWarehouse("W")).thenReturn(warehouse);
        var update = new WarehouseUpdateParam();
        update.setWarehouseId("W");
        update.setWarehouseCode("A01");
        update.setSysOrgId("org");
        update.setTimeZone("UTC");
        update.setVersion(0L);
        assertThat(facade.doUpdateById(update).getCode()).isEqualTo(ResultCode.VERSION_CONFLICT.getCode());
        update.setVersion(1L);
        assertThat(facade.doUpdateById(update).getCode()).isEqualTo(ResultCode.IMMUTABLE_FIELD.getCode());
        update.setWarehouseCode("a01");
        when(warehouses.updateById(warehouse)).thenReturn(true);
        assertThat(facade.doUpdateById(update).getData()).isEqualTo("W");
        verifyNoInteractions(links, customers);
    }
}
