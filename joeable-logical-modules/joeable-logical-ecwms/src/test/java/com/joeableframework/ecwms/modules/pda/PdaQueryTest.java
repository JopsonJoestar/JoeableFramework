package com.joeableframework.ecwms.modules.pda;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.service.ISkuPackService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuService;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.pda.controller.PdaQueryController;
import com.joeableframework.ecwms.modules.pda.facade.impl.PdaQueryFacade;
import com.joeableframework.ecwms.modules.pda.facade.support.PdaPositionCapacityAssembler;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class PdaQueryTest {

    private final DataAccessScope access = mock(DataAccessScope.class);
    private final LocnerCountGuard guard = mock(LocnerCountGuard.class);
    private final IStockItemService stock = mock(IStockItemService.class);
    private final IWareBinService bins = mock(IWareBinService.class);
    private final ISkuService products = mock(ISkuService.class);
    private final PdaQueryFacade facade = new PdaQueryFacade(access, guard, stock, bins, products,
            mock(ISkuPackService.class), mock(PdaPositionCapacityAssembler.class));

    @Test
    void stockOnlyScanKeepsLeadingZerosAndDeduplicatesOriginsWithoutReadingMasterData() throws Exception {
        when(access.hasPermission("Ecwms:Pda:Query:Stock")).thenReturn(true);
        var row = new StockRow();
        row.setPalletNo("001");
        row.setWareBinCode("001");
        row.setWareBinId("bin");
        row.setSkuId("sku");
        row.setSkuCode("product");
        row.setSkuMatched(true);
        when(stock.listDetails(any())).thenReturn(new PageResult<>(List.of(row, row), 2));
        standaloneSetup(new PdaQueryController(facade)).setControllerAdvice(new GlobalExceptionHandler()).build()
                .perform(get("/pda/query/scan").param("warehouseId", "warehouse").param("keyword", "001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].code").value("001"))
                .andExpect(jsonPath("$.data[1].kind").value("BIN"))
                .andExpect(jsonPath("$.data[2].kind").value("SKU"));
        verify(access).requireWarehouse("warehouse");
        verify(guard).checkRead("warehouse");
        verifyNoInteractions(products, bins);
    }

    @Test
    void activeBlindCountBlocksScanAndBalancesBeforeLoadingAnyRows() {
        doThrow(new BusinessException(ResultCode.FORBIDDEN)).when(guard).checkRead("warehouse");
        var query = new StockPageQuery();
        query.setWarehouseId("warehouse");
        assertThrows(BusinessException.class, () -> facade.doScan("warehouse", "001"));
        assertThrows(BusinessException.class, () -> facade.doStock(query));
        assertThrows(BusinessException.class, () -> facade.doPallet(query));
        assertThrows(BusinessException.class, () -> facade.doBin(query));
        assertThrows(BusinessException.class, () -> facade.doWorkStock(query));
        verifyNoInteractions(stock, products, bins);
    }
}
