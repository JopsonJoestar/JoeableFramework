package com.joeableframework.ecwms.modules.locin.controller;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.ecwms.modules.locin.controller.LocinJobPlanController;
import com.joeableframework.ecwms.modules.locin.controller.LocinJobPutController;
import com.joeableframework.ecwms.modules.locin.facade.ILocinJobPlanFacade;
import com.joeableframework.ecwms.modules.locin.facade.ILocinJobPutFacade;
import com.joeableframework.ecwms.modules.pda.controller.PdaLocinController;
import com.joeableframework.ecwms.modules.pda.facade.IPdaLocinFacade;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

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

class PutawayControllerTest {

    private final ILocinJobPlanFacade plans = mock(ILocinJobPlanFacade.class);
    private final ILocinJobPutFacade web = mock(ILocinJobPutFacade.class);
    private final IPdaLocinFacade pda = mock(IPdaLocinFacade.class);
    private final MockMvc mvc = standaloneSetup(new LocinJobPlanController(plans),
            new LocinJobPutController(web), new PdaLocinController(pda))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void actualPutawayForWebAndPdaUsesTheSameSourceAndExecutionKey() throws Exception {
        when(web.doPutaway(any())).thenReturn(R.ok("event"));
        when(pda.doPutaway(any())).thenReturn(R.ok("event"));
        for (String path : List.of("/locin/job-put/putaway", "/pda/locin/putaway")) {
            mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("""
                    {"locinJobId":"job","version":3,"eventKey":"same",
                     "items":[{"stockItemId":"source","wareBinId":"actual","qty":"60.000001","palletNo":"PL002"}]}
                    """)).andExpect(jsonPath("$.data").value("event"));
        }
        verify(web).doPutaway(argThat(p -> p.getItems().getFirst().getQty().toPlainString().equals("60.000001")
                && p.getItems().getFirst().getWareBinId().equals("actual")));
        verify(pda).doPutaway(argThat(p -> p.getEventKey().equals("same") && p.getVersion() == 3
                && p.getItems().getFirst().getStockItemId().equals("source")));
    }

    @Test
    void malformedPlanAndInvalidTransferLinesNeverReachTheFacade() throws Exception {
        mvc.perform(post("/locin/job-plan/create").contentType(MediaType.APPLICATION_JSON).content("""
                {"locinJobId":"job","version":3,"stockItemId":"item","items":[{"wareBinId":"bin","qty":"0"}]}
                """)).andExpect(jsonPath("$.code").value(4000));
        for (String path : List.of("/locin/job-put/putaway", "/pda/locin/putaway")) {
            mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("""
                    {"locinJobId":"job","version":3,"eventKey":"test",
                     "items":[{"stockItemId":"one","wareBinId":"bin","qty":10},
                              {"stockItemId":"two","wareBinId":"bin","qty":"0.0000001"}]}
                    """)).andExpect(jsonPath("$.code").value(4000));
            mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("""
                    {"locinJobId":"job","eventKey":"test",
                     "items":[{"stockItemId":"one","wareBinId":"bin","qty":10}]}
                    """)).andExpect(jsonPath("$.code").value(4000));
        }
        verifyNoInteractions(web, pda, plans);
    }

    @Test
    void sourceFilterPreservesLeadingZerosAndPalletNumber() throws Exception {
        when(web.doPendingPutaway("job", "0001")).thenReturn(R.ok(List.of()));
        when(pda.doPendingPutaway("job", null, "PL001")).thenReturn(R.ok(List.of()));
        mvc.perform(get("/locin/job-put/pending-putaway").param("locinJobId", "job").param("barcode", "0001"))
                .andExpect(jsonPath("$.code").value(0));
        mvc.perform(get("/pda/locin/pending-putaway").param("locinJobId", "job").param("palletNo", "PL001"))
                .andExpect(jsonPath("$.code").value(0));
        verify(web).doPendingPutaway("job", "0001");
        verify(pda).doPendingPutaway("job", null, "PL001");
    }
}
