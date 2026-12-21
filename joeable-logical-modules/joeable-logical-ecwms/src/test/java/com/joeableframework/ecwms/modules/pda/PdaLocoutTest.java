package com.joeableframework.ecwms.modules.pda;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.ecwms.common.enums.LoadSelectionEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuPackService;
import com.joeableframework.ecwms.modules.basedata.service.IVehicleService;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LoadConfirmParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickConfirmParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.PickExceptionParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ReviewConfirmParam;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutLoadFacade;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutPickFacade;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutReviewFacade;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobPickItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobReviewItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobWaveService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutLoadItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutLoadService;
import com.joeableframework.ecwms.modules.pda.controller.PdaLoadController;
import com.joeableframework.ecwms.modules.pda.controller.PdaPickController;
import com.joeableframework.ecwms.modules.pda.controller.PdaReviewController;
import com.joeableframework.ecwms.modules.pda.domain.dto.param.PdaPickQuery;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaLocout;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaLocoutLine;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaPack;
import com.joeableframework.ecwms.modules.pda.facade.IPdaLocoutFacade;
import com.joeableframework.ecwms.modules.pda.facade.impl.PdaLocoutFacade;
import com.joeableframework.ecwms.modules.pda.facade.support.PdaLocoutLineAssembler;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockOriginService;
import com.joeableframework.security.annotation.HasPermission;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class PdaLocoutTest {

    @Test
    void pickReviewAndLoadKeepTheirOwnPermissionsAndUseTheSameExecutionFacadesAsWeb() throws Exception {
        var scan = mock(IPdaLocoutFacade.class);
        var pick = mock(ILocoutPickFacade.class);
        var review = mock(ILocoutReviewFacade.class);
        var load = mock(ILocoutLoadFacade.class);
        var mvc = standaloneSetup(new PdaPickController(scan, pick), new PdaReviewController(scan, review),
                new PdaLoadController(scan, load)).setControllerAdvice(new GlobalExceptionHandler()).build();
        when(scan.doScanPick(any())).thenReturn(R.ok(new PdaLocout("wv", "001", 5L,
                "Asia/Shanghai", "委托人", null, null, null, List.of(), List.of())));
        mvc.perform(get("/pda/pick/scan").param("warehouseId", "w").param("number", "001").param("wave", "true"))
                .andExpect(jsonPath("$.data.number").value("001"));
        verify(scan).doScanPick(argThat(query -> query.getWave() && "001".equals(query.getNumber())));
        mvc.perform(post("/pda/pick/confirm").contentType(MediaType.APPLICATION_JSON).content("""
                {"eventKey":"execution","warehouseId":"w","locoutJobWaveId":"wv","sourceBin":"010",
                 "targetBin":"R01","qty":45,"barcode":"001","items":[{"id":"p1","version":6},{"id":"p2","version":7}]}
                """)).andExpect(jsonPath("$.data").value(true));
        verify(pick).doConfirm(argThat(param -> param.getItems().size() == 2 && "wv".equals(param.getLocoutJobWaveId())
                && "001".equals(param.getBarcode()) && "execution".equals(param.getEventKey())));
        mvc.perform(post("/pda/pick/exception").contentType(MediaType.APPLICATION_JSON).content("""
                {"warehouseId":"w","locoutJobPickItemId":"p","version":6,"reason":"缺货"}
                """)).andExpect(jsonPath("$.data").value(true));
        verify(pick).doException(argThat(param -> "p".equals(param.getLocoutJobPickItemId())));
        mvc.perform(post("/pda/review/confirm").contentType(MediaType.APPLICATION_JSON).content("""
                {"warehouseId":"w","locoutJobId":"j","locoutJobPickItemId":"p","version":7,
                 "eventKey":"review","barcode":"001","qty":10}
                """)).andExpect(jsonPath("$.data").value(true));
        verify(review).doConfirm(argThat(param -> "j".equals(param.getLocoutJobId()) && "001".equals(param.getBarcode())));
        when(load.doConfirm(any())).thenReturn("load");
        mvc.perform(post("/pda/load/confirm").contentType(MediaType.APPLICATION_JSON).content("""
                {"warehouseId":"w","selectionMode":"REVIEW","eventKey":"load","vehicleNo":"QA7",
                 "items":[{"id":"r","version":3,"piece":0.123456}]}
                """)).andExpect(jsonPath("$.data").value("load"));
        verify(load).doConfirm(argThat(param -> param.getSelectionMode() == LoadSelectionEnum.REVIEW
                && new BigDecimal("0.123456").equals(param.getItems().getFirst().getPiece())));
        assertEquals("Ecwms:Pda:Pick:Confirm", PdaPickController.class.getMethod("doConfirm", PickConfirmParam.class)
                .getAnnotation(HasPermission.class).value());
        assertEquals("Ecwms:Pda:Pick:Exception", PdaPickController.class.getMethod("doException", PickExceptionParam.class)
                .getAnnotation(HasPermission.class).value());
        assertEquals("Ecwms:Pda:Review:Confirm", PdaReviewController.class.getMethod("doConfirm", ReviewConfirmParam.class)
                .getAnnotation(HasPermission.class).value());
        assertEquals("Ecwms:Pda:Load:Confirm", PdaLoadController.class.getMethod("doConfirm", LoadConfirmParam.class)
                .getAnnotation(HasPermission.class).value());
    }

    @Test
    void blindCountBlocksEveryOutboundLookupBeforeAnyDocumentIsFetched() {
        var access = mock(DataAccessScope.class);
        var guard = mock(LocnerCountGuard.class);
        var jobs = mock(ILocoutJobService.class);
        var waves = mock(ILocoutJobWaveService.class);
        var lines = mock(PdaLocoutLineAssembler.class);
        var facade = new PdaLocoutFacade(access, guard, jobs, waves, mock(ILocoutJobPickItemService.class),
                mock(ILocoutJobReviewItemService.class), mock(ILocoutLoadItemService.class),
                mock(ILocoutLoadService.class), mock(IVehicleService.class), mock(ICustomerService.class), lines);
        doThrow(new BusinessException(ResultCode.FORBIDDEN)).when(guard).checkRead("w");
        var query = new PdaPickQuery();
        query.setWarehouseId("w");
        query.setNumber("001");
        query.setWave(false);
        assertThrows(BusinessException.class, () -> facade.doScanPick(query));
        query.setWave(true);
        assertThrows(BusinessException.class, () -> facade.doScanPick(query));
        assertThrows(BusinessException.class, () -> facade.doScanReview("w", "001"));
        assertThrows(BusinessException.class, () -> facade.doScanLoad("w", "001"));
        verifyNoInteractions(jobs, waves, lines);
    }

    @Test
    void waveScanGroupsOnlyMatchingSourcesAndLimitsBarcodesToCurrentPackaging() {
        var stock = mock(IStockItemService.class);
        var origins = mock(IStockOriginService.class);
        var bins = mock(IWareBinService.class);
        var customers = mock(ICustomerService.class);
        var packs = mock(ISkuPackService.class);
        var loader = new PdaLocoutLineAssembler(mock(DataAccessScope.class), stock, origins, bins, customers, packs);
        var rows = new ArrayList<PdaLocoutLine>();
        var items = new ArrayList<StockItem>();
        var sources = new ArrayList<StockOrigin>();
        for (String id : List.of("1", "2", "3")) {
            var row = new PdaLocoutLine();
            row.setId(id);
            rows.add(row);
            var item = new StockItem();
            item.setStockItemId(id);
            item.setStockOriginId(id);
            item.setSkuId("sku");
            item.setWarehouseId("w");
            item.setEntrusterId("owner");
            item.setShipperId("3".equals(id) ? "other" : "shipper");
            item.setWareBinId("bin");
            items.add(item);
            var source = new StockOrigin();
            source.setStockOriginId(id);
            source.setEntrusterId("owner");
            source.setWarehouseId("w");
            source.setPackId("pack");
            sources.add(source);
        }
        var bin = new WareBin();
        bin.setWareBinId("bin");
        bin.setWareBinCode("A01");
        bin.setWarehouseId("w");
        var barcode = new PdaPack();
        barcode.setSkuId("sku");
        barcode.setPackId("pack");
        barcode.setBarcode("001");
        barcode.setRatio(BigDecimal.TEN);
        var other = new PdaPack();
        other.setSkuId("sku");
        other.setPackId("other");
        other.setBarcode("002");
        when(stock.listByIds(any())).thenReturn(items);
        when(origins.listByIds(any())).thenReturn(sources);
        when(bins.listByIds(any())).thenReturn(List.of(bin));
        when(packs.listPacks(List.of("sku"))).thenReturn(List.of(barcode, other));
        var ids = Map.of("1", "1", "2", "2", "3", "3");
        loader.fill(rows, ids, "w", "owner", true);
        assertEquals(rows.getFirst().getGroupNo(), rows.get(1).getGroupNo());
        assertNotEquals(rows.getFirst().getGroupNo(), rows.getLast().getGroupNo());
        assertEquals(List.of(barcode), rows.getFirst().getPacks());
        assertThrows(BusinessException.class, () -> loader.fill(rows, ids, "other", "owner", true));
    }
}
