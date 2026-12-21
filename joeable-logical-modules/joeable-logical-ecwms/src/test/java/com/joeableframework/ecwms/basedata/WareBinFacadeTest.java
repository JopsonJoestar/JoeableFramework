package com.joeableframework.ecwms.basedata;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import com.joeableframework.ecwms.common.enums.WareBinTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.controller.WareBinController;
import com.joeableframework.ecwms.modules.basedata.convert.WareBinConvert;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinBatchCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinBatchUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinCapacityQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinSelectionParam;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareZone;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.facade.IWareBinFacade;
import com.joeableframework.ecwms.modules.basedata.facade.impl.WareBinFacade;
import com.joeableframework.ecwms.modules.basedata.service.IUnitService;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.basedata.service.IWareZoneService;
import org.apache.ibatis.executor.BatchResult;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class WareBinFacadeTest {

    private final IWareBinService bins = mock(IWareBinService.class);
    private final IWareZoneService zones = mock(IWareZoneService.class);
    private final IUnitService units = mock(IUnitService.class);
    private final DataAccessScope access = mock(DataAccessScope.class);
    private final WareBinFacade facade = new WareBinFacade(bins, zones, units, Mappers.getMapper(WareBinConvert.class), access, mock(), mock());

    @Test
    void rejectsMissingRowsExcessRowsAndIncompleteReferencesAtHttpBoundary() throws Exception {
        var target = mock(IWareBinFacade.class);
        var mvc = standaloneSetup(new WareBinController(target)).setControllerAdvice(new GlobalExceptionHandler()).build();
        String selection = "{\"wareBinId\":\"one\",\"version\":0}";
        for (String rows : List.of("", "null", "{}", (selection + ",").repeat(1000) + selection)) {
            mvc.perform(post("/basedata/ware-bin/batch-update").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"warehouseId\":\"W\",\"items\":[" + rows + "],\"enabled\":false}"))
                    .andExpect(jsonPath("$.code").value(not(0)));
        }
        verifyNoInteractions(target);
    }

    @Test
    void convertsDimensionsThroughCompatiblePhysicalUnitsOnly() {
        Unit metres = unit("M", UnitTypeEnum.L, "m", null, "1");
        Unit cm = unit("CM", UnitTypeEnum.L, "cm", "M", "0.01");
        Unit area = unit("A", UnitTypeEnum.A, "m²", null, "1");
        Unit volume = unit("V", UnitTypeEnum.V, "m³", null, "1");
        Unit litre = unit("L", UnitTypeEnum.V, "L", "V", "0.001");
        when(units.listForCapacity(any())).thenReturn(List.of(metres, cm, area, volume, litre));
        var query = new WareBinCapacityQuery();
        query.setSizeUnit("CM");
        query.setWareBinLength(BigDecimal.valueOf(200));
        query.setWareBinWidth(BigDecimal.valueOf(100));
        query.setWareBinHeight(BigDecimal.valueOf(150));
        var result = facade.doCapacity(query).getData();
        assertThat(result.getArea()).isEqualByComparingTo("2");
        assertThat(result.getVolume()).isEqualByComparingTo("3");
        query.setVolumeUnit("L");
        assertThat(facade.doCapacity(query).getData().getVolume()).isEqualByComparingTo("3000");
        litre.setBaseUnitId("other");
        assertThat(facade.doCapacity(query).getData().getVolume()).isNull();
        cm.setBaseUnitId("other");
        assertThat(facade.doCapacity(query).getData().getArea()).isNull();
    }

    private static Unit unit(String id, UnitTypeEnum type, String symbol, String baseId, String rate) {
        var unit = new Unit();
        unit.setUnitId(id);
        unit.setUnitCode(id);
        unit.setUnitSymbol(symbol);
        unit.setBaseUnitId(baseId);
        unit.setConversionRate(new BigDecimal(rate));
        unit.setUnitType(type);
        return unit;
    }

    @Test
    void duplicateBarcodeAndZoneOutsideWarehouseBlockTheWholeBatch() {
        var warehouse = new Warehouse();
        warehouse.setWarehouseId("W");
        warehouse.setEnabled(true);
        when(access.visibleWarehouse("W")).thenReturn(warehouse);
        var zone = new WareZone();
        zone.setWareZoneId("Z");
        zone.setWarehouseId("W");
        zone.setEnabled(true);
        when(zones.listByIds(any())).thenReturn(List.of(zone));
        var param = new WareBinBatchCreateParam();
        param.setWarehouseId("W");
        param.setItems(List.of(bin("01"), bin("02")));
        assertThatThrownBy(() -> facade.doBatchCreate(param)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("条码重复");
        zone.setWarehouseId("other");
        assertThatThrownBy(() -> facade.doBatchCreate(param)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("库区不属于当前仓库");
        verify(bins, never()).saveBatch(any());
    }

    private static WareBinCreateParam bin(String code) {
        var bin = new WareBinCreateParam();
        bin.setWarehouseId("W");
        bin.setWareZoneId("Z");
        bin.setWareBinType(WareBinTypeEnum.SHELF);
        bin.setWareBinCode(code);
        bin.setWareBinName(code);
        bin.setWareBinBarcode("same");
        bin.setWareBinRow(1);
        bin.setWareBinColumn(1);
        bin.setWareBinLayer(1);
        bin.setPutOrder(1);
        bin.setPickOrder(1);
        return bin;
    }

    @Test
    void explicitZeroAndFalseAreKeptAndConcurrentChangesAbortTheBatch() {
        var row = new WareBin();
        row.setWareBinId("B");
        row.setWarehouseId("W");
        row.setWareBinCode("A01");
        row.setVersion(1L);
        row.setEnabled(true);
        row.setMaxPalletQty(BigDecimal.TEN);
        row.setMaxVolume(BigDecimal.valueOf(3));
        row.setVolumeUnit("003");
        when(bins.listByIds(any())).thenReturn(List.of(row));
        var param = new WareBinBatchUpdateParam();
        var selected = new WareBinSelectionParam();
        selected.setWareBinId("B");
        selected.setVersion(0L);
        param.setItems(List.of(selected));
        param.setWarehouseId("W");
        param.setEnabled(false);
        assertThat(facade.doBatchUpdate(param).getCode()).isEqualTo(ResultCode.FORBIDDEN.getCode());
        when(access.hasPermission("Ecwms:BaseData:WareBin:Enabled")).thenReturn(true);
        param.setMaxPalletQty(BigDecimal.ZERO);
        param.setMaxQty(BigDecimal.ZERO);
        assertThat(facade.doBatchUpdate(param).getCode()).isEqualTo(ResultCode.VERSION_CONFLICT.getCode());
        selected.setVersion(1L);
        param.setWareBinLength(BigDecimal.ONE);
        assertThat(facade.doBatchUpdate(param).getCode()).isEqualTo(ResultCode.INVALID_ARGUMENT.getCode());
        param.setWareBinLength(null);
        var batch = new BatchResult(null, "update");
        batch.addParameterObject(row);
        batch.setUpdateCounts(new int[]{1});
        when(bins.updateBatchResultsById(any())).thenReturn(List.of(batch));
        assertThat(facade.doBatchUpdate(param).getData()).isEqualTo(1);
        assertThat(row.getMaxPalletQty()).isZero();
        assertThat(row.getMaxQty()).isZero();
        assertThat(row.getEnabled()).isFalse();
        assertThat(row.getMaxVolume()).isEqualByComparingTo("3");
        assertThat(row.getWareBinCode()).isEqualTo("A01");
        batch.setUpdateCounts(new int[]{0});
        assertThatThrownBy(() -> facade.doBatchUpdate(param)).isInstanceOf(BusinessException.class)
                .hasMessage(ResultCode.VERSION_CONFLICT.getMessage());
    }
}
