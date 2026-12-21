package com.joeableframework.ecwms.modules.basedata.facade.impl;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import com.joeableframework.ecwms.modules.basedata.convert.UnitConvert;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.service.IUnitService;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UnitFacadeTest {

    private final IUnitService unitService = mock(IUnitService.class);
    private final UnitFacade facade = new UnitFacade(unitService, Mappers.getMapper(UnitConvert.class), null, null, null);

    private static Unit weight(String id, String baseId, String rate) {
        var unit = new Unit();
        unit.setUnitId(id);
        unit.setUnitCode(id);
        unit.setUnitType(UnitTypeEnum.W);
        unit.setDecimalPlaces(6);
        unit.setConversionRate(new BigDecimal(rate));
        unit.setBaseUnitId(baseId);
        unit.setEnabled(true);
        unit.setVersion(0L);
        return unit;
    }

    @Test
    void convertsBySharedRootWithDecimalPrecision() {
        Unit kg = weight("001", null, "1.000000000000");
        Unit gram = weight("002", "001", "0.001");
        Unit ton = weight("003", "001", "1000");
        assertThat(UnitFacade.convert(gram, kg, new BigDecimal("2500"))).isEqualByComparingTo("2.5");
        assertThat(UnitFacade.convert(ton, kg, new BigDecimal("2"))).isEqualByComparingTo("2000");
        assertThat(UnitFacade.convert(gram, ton, BigDecimal.ONE)).isEqualByComparingTo("0.000001");
        assertThat(UnitFacade.convert(gram, kg, BigDecimal.ZERO)).isZero();
        gram.setUnitType(UnitTypeEnum.L);
        assertThatThrownBy(() -> UnitFacade.convert(gram, kg, BigDecimal.ONE)).isInstanceOf(BusinessException.class);
    }

    @Test
    void rejectsNestedOrDisabledBases() {
        var param = new UnitCreateParam();
        param.setUnitType(UnitTypeEnum.W);
        param.setBaseUnitId("002");
        param.setConversionRate(BigDecimal.ONE);
        var base = weight("002", "001", "0.001");
        when(unitService.getByIdForUpdate("002")).thenReturn(Optional.of(base));
        assertThatThrownBy(() -> facade.doCreate(param)).isInstanceOf(BusinessException.class);
        base.setBaseUnitId(null);
        base.setConversionRate(BigDecimal.ONE);
        base.setEnabled(false);
        assertThatThrownBy(() -> facade.doCreate(param)).isInstanceOf(BusinessException.class);
    }

    @Test
    void rejectsCodeChangesAndStaleVersions() {
        var original = weight("001", null, "1");
        when(unitService.getByIdForUpdate("001")).thenReturn(Optional.of(original));
        var param = new UnitUpdateParam();
        param.setUnitId("001");
        param.setUnitCode("002");
        param.setVersion(0L);
        assertThatThrownBy(() -> facade.doUpdateById(param)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("代码");
        param.setUnitCode("001");
        param.setVersion(1L);
        assertThatThrownBy(() -> facade.doUpdateById(param)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("数据已变化");
        verify(unitService, never()).updateById(original);
    }
}
