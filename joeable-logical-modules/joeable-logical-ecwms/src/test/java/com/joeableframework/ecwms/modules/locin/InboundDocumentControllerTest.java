package com.joeableframework.ecwms.modules.locin;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.ecwms.modules.locin.controller.LocinJobController;
import com.joeableframework.ecwms.modules.locin.controller.LocinOrderController;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinJobDetail;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinJobTaskItemRow;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinTotals;
import com.joeableframework.ecwms.modules.locin.facade.ILocinJobFacade;
import com.joeableframework.ecwms.modules.locin.facade.ILocinOrderFacade;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class InboundDocumentControllerTest {

    private final ILocinOrderFacade orders = mock(ILocinOrderFacade.class);
    private final ILocinJobFacade jobs = mock(ILocinJobFacade.class);
    private final MockMvc mvc = standaloneSetup(new LocinOrderController(orders), new LocinJobController(jobs))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void bindsNumericStatusForPageQueries() throws Exception {
        when(orders.doPageGrid(any())).thenReturn(R.ok(new PageResult<>(List.of(), 0L)));
        mvc.perform(get("/locin/order/page").param("locinStatus", "0")
                        .param("page", "1").param("pageSize", "20"))
                .andExpect(jsonPath("$.code").value(0));
        verify(orders).doPageGrid(argThat(query -> query.getLocinStatus() == 0));
    }

    @Test
    void rendersPreciseQuantitiesWithoutLosingDigitsInTheBrowser() throws Exception {
        var row = new LocinJobTaskItemRow();
        row.setShortQty(new BigDecimal("5.000000"));
        var total = new LocinTotals();
        total.setTaskQty(new BigDecimal("999999999999.999999"));
        var job = new LocinJobDetail();
        job.setItems(List.of(row));
        job.setTotals(List.of(total));
        when(jobs.doGetById("job", false)).thenReturn(R.ok(job));
        mvc.perform(get("/locin/job/get-by-id").param("locinJobId", "job"))
                .andExpect(jsonPath("$.data.items[0].shortQty").isString())
                .andExpect(jsonPath("$.data.items[0].shortQty").value("5.000000"))
                .andExpect(jsonPath("$.data.totals[0].taskQty").value("999999999999.999999"));
    }

    @Test
    void acceptsSplitTasksAndPreservesDecimalQuantities() throws Exception {
        when(jobs.doCreate(any())).thenReturn(R.ok("job"));
        mvc.perform(post("/locin/job/create").contentType(MediaType.APPLICATION_JSON).content("""
                {"locinOrderId":"order","warehouseId":"wh","entrusterId":"e","locinType":"CONSIGNMENT","bonded":false,
                 "items":[{"locinOrderItemId":"line","skuId":"sku","shipperId":"owner","packId":"pack",
                            "taskQty":"96","taskPiece":"0.960000","pieceUnit":"120","palletNo":"PL001"}]}
                """)).andExpect(jsonPath("$.data").value("job"));
        verify(jobs).doCreate(argThat(p -> p.getItems().getFirst().getTaskPiece().toPlainString().equals("0.960000")
                && "PL001".equals(p.getItems().getFirst().getPalletNo())));
    }

    @Test
    void rejectsMissingVersionEmptyLinesAndNonpositiveQuantity() throws Exception {
        mvc.perform(post("/locin/job/audit").contentType(MediaType.APPLICATION_JSON).content("""
                {"locinJobId":"job","audit":true}
                """)).andExpect(jsonPath("$.code").value(4000));
        mvc.perform(post("/locin/order/create").contentType(MediaType.APPLICATION_JSON).content("""
                {"warehouseId":"wh","entrusterId":"e","locinType":"PURCHASE","bonded":false,"items":[]}
                """)).andExpect(jsonPath("$.code").value(4000));
        mvc.perform(post("/locin/order/create").contentType(MediaType.APPLICATION_JSON).content("""
                {"warehouseId":"wh","entrusterId":"e","locinType":"PURCHASE","bonded":false,
                "items":[{"skuId":"sku","shipperId":"owner","packId":"pack","orderQty":0}]}
                """)).andExpect(jsonPath("$.code").value(4000));
        verifyNoInteractions(orders, jobs);
    }

    @Test
    void allowsRemovingAllReferencesWithoutDeletingFiles() throws Exception {
        when(jobs.doAttachments(any())).thenReturn(R.ok());
        mvc.perform(post("/locin/job/attachments").contentType(MediaType.APPLICATION_JSON).content("""
                {"locinJobId":"job","version":1,"attachments":[]}
                """));
        verify(jobs).doAttachments(argThat(p -> p.getAttachments().isEmpty()));
    }
}
