package com.joeableframework.ecwms.modules.locout;

import com.joeableframework.ecwms.modules.locout.controller.LocoutTaskController;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutTaskFacade;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.ecwms.modules.locout.controller.LocoutJobController;
import com.joeableframework.ecwms.modules.locout.controller.LocoutOrderController;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutJobDetail;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutJobTaskItemRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutTotals;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutJobFacade;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutOrderFacade;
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

class OutboundDocumentControllerTest {

    private final ILocoutOrderFacade orders = mock(ILocoutOrderFacade.class);
    private final ILocoutJobFacade jobs = mock(ILocoutJobFacade.class);
    private final ILocoutTaskFacade tasks = mock(ILocoutTaskFacade.class);
    private final MockMvc mvc = standaloneSetup(new LocoutOrderController(orders), new LocoutJobController(jobs),
            new LocoutTaskController(tasks))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void bindsNumericStatusForPageQueries() throws Exception {
        when(orders.doPageGrid(any())).thenReturn(R.ok(new PageResult<>(List.of(), 0L)));
        mvc.perform(get("/locout/order/page").param("locoutStatus", "0")
                        .param("page", "1").param("pageSize", "20"))
                .andExpect(jsonPath("$.code").value(0));
        verify(orders).doPageGrid(argThat(query -> query.getLocoutStatus() == 0));
    }

    @Test
    void rendersPreciseQuantitiesWithoutLosingDigitsInTheBrowser() throws Exception {
        var row = new LocoutJobTaskItemRow();
        row.setPlanQty(new BigDecimal("5.000000"));
        var total = new LocoutTotals();
        total.setTaskQty(new BigDecimal("999999999999.999999"));
        var job = new LocoutJobDetail();
        job.setItems(List.of(row));
        job.setTotals(List.of(total));
        when(jobs.doGetById("job", false)).thenReturn(R.ok(job));
        mvc.perform(get("/locout/job/get-by-id").param("locoutJobId", "job"))
                .andExpect(jsonPath("$.data.items[0].planQty").isString())
                .andExpect(jsonPath("$.data.items[0].planQty").value("5.000000"))
                .andExpect(jsonPath("$.data.totals[0].taskQty").value("999999999999.999999"));
    }

    @Test
    void acceptsSplitTasksAndPreservesDecimalQuantities() throws Exception {
        when(jobs.doCreateFromOrder(any())).thenReturn(R.ok("job"));
        mvc.perform(post("/locout/job/create-from-order").contentType(MediaType.APPLICATION_JSON).content("""
                {"locoutOrderId":"order","warehouseId":"wh","entrusterId":"e","locoutType":"CONSIGNMENT","bonded":false,
                 "items":[{"locoutOrderItemId":"line","skuId":"sku","shipperId":"owner","packId":"pack",
                            "taskQty":"96","taskPiece":"0.960000","pieceUnit":"120","palletNo":"PL001"}]}
                """)).andExpect(jsonPath("$.data").value("job"));
        verify(jobs).doCreateFromOrder(argThat(p -> p.getItems().getFirst().getTaskPiece().toPlainString().equals("0.960000")
                && "PL001".equals(p.getItems().getFirst().getPalletNo())));
    }

    @Test
    void rejectsMissingVersionEmptyLinesAndNonpositiveQuantity() throws Exception {
        mvc.perform(post("/locout/job/audit").contentType(MediaType.APPLICATION_JSON).content("""
                {"locoutJobId":"job","audit":true}
                """)).andExpect(jsonPath("$.code").value(4000));
        mvc.perform(post("/locout/order/create").contentType(MediaType.APPLICATION_JSON).content("""
                {"warehouseId":"wh","entrusterId":"e","locoutType":"SALES","bonded":false,"items":[]}
                """)).andExpect(jsonPath("$.code").value(4000));
        mvc.perform(post("/locout/order/create").contentType(MediaType.APPLICATION_JSON).content("""
                {"warehouseId":"wh","entrusterId":"e","locoutType":"SALES","bonded":false,
                "items":[{"skuId":"sku","shipperId":"owner","packId":"pack","orderQty":0}]}
                """)).andExpect(jsonPath("$.code").value(4000));
        verifyNoInteractions(orders, jobs);
    }

    @Test
    void allowsRemovingAllReferencesWithoutDeletingFiles() throws Exception {
        when(jobs.doAttachments(any())).thenReturn(R.ok());
        mvc.perform(post("/locout/job/attachments").contentType(MediaType.APPLICATION_JSON).content("""
                {"locoutJobId":"job","version":1,"attachments":[]}
                """));
        verify(jobs).doAttachments(argThat(p -> p.getAttachments().isEmpty()));
    }

    @Test
    void planRequiresExplicitTaskRowsAndVersions() throws Exception {
        for (var payload : List.of(
                "{\"eventKey\":\"k\",\"locoutJobId\":\"job\"}",
                "{\"eventKey\":\"k\",\"items\":[]}",
                "{\"eventKey\":\"k\",\"items\":[{\"locoutJobTaskItemId\":\"task\"}]}",
                "{\"eventKey\":\"k\",\"items\":[{\"locoutJobId\":\"job\",\"version\":1}]}")) {
            mvc.perform(post("/locout/job-task/plan").contentType(MediaType.APPLICATION_JSON).content(payload))
                    .andExpect(jsonPath("$.code").value(4000));
        }
        verifyNoInteractions(tasks);
    }

    @Test
    void acceptsOrderedTasksAcrossJobsWithoutTakingAJobId() throws Exception {
        when(tasks.doPlanPreview(any())).thenReturn(List.of());
        mvc.perform(post("/locout/job-task/plan-preview").contentType(MediaType.APPLICATION_JSON).content("""
                {"items":[{"locoutJobTaskItemId":"T2","version":4},{"locoutJobTaskItemId":"T1","version":5,
                "stocks":[{"stockItemId":"stock","qty":"0.000001"}]}]}
                """)).andExpect(jsonPath("$.code").value(0));
        verify(tasks).doPlanPreview(argThat(input -> input.getItems().size() == 2
                && "T2".equals(input.getItems().getFirst().getLocoutJobTaskItemId())
                && input.getItems().getLast().getStocks().getFirst().getQty().toPlainString().equals("0.000001")));
    }
}
