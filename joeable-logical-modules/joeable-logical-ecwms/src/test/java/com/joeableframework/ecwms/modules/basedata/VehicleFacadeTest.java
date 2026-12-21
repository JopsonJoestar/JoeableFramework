package com.joeableframework.ecwms.modules.basedata;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.catalog.StandardDataValidator;
import com.joeableframework.ecwms.modules.basedata.convert.VehicleConvert;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehicleCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehicleUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Vehicle;
import com.joeableframework.ecwms.modules.basedata.facade.impl.VehicleFacade;
import com.joeableframework.ecwms.modules.basedata.service.IVehicleService;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VehicleFacadeTest {

    private final IVehicleService vehicles = mock(IVehicleService.class);
    private final DataAccessScope access = mock(DataAccessScope.class);
    private final StandardDataValidator standardData = mock(StandardDataValidator.class);
    private final VehicleFacade facade = new VehicleFacade(vehicles, Mappers.getMapper(VehicleConvert.class), access, standardData, mock());

    @Test
    void weightZeroRequiresWeightUnitAndPreservesLeadingZeros() {
        var input = new VehicleCreateParam();
        input.setVehicleWeight(BigDecimal.ZERO);
        assertThrows(BusinessException.class, () -> facade.doCreate(input));
        verify(vehicles, never()).save(any());
        input.setWeightUnit("001");
        when(vehicles.save(any())).thenReturn(true);
        facade.doCreate(input);
        verify(standardData).requireUnit("001", UnitTypeEnum.W);
    }

    @Test
    void protectsDriverIdentityWhenSavingOtherFields() {
        Vehicle existing = new Vehicle();
        existing.setDriverIdCard("0000123456789");
        existing.setVersion(0L);
        when(vehicles.getOptById("v")).thenReturn(Optional.of(existing));
        when(vehicles.getByIdForUpdate("v")).thenReturn(Optional.of(existing));
        when(vehicles.updateById(existing)).thenReturn(true);
        var update = new VehicleUpdateParam();
        update.setVehicleId("v");
        update.setVersion(0L);
        var masked = facade.doGetById("v").getDriverIdCard();
        assertEquals("****6789", masked);
        update.setDriverIdCard(masked);
        facade.doUpdateById(update);
        assertEquals("0000123456789", existing.getDriverIdCard());
        update.setDriverIdCard("0000987654321");
        assertThrows(BusinessException.class, () -> facade.doUpdateById(update));
        verify(vehicles).updateById(existing);
    }
}
