package com.joeableframework.ecwms.modules.locout;

import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.ecwms.common.enums.LoadSelectionEnum;
import com.joeableframework.ecwms.modules.locout.controller.LocoutLoadController;
import com.joeableframework.ecwms.modules.locout.controller.LocoutPickController;
import com.joeableframework.ecwms.modules.locout.controller.LocoutReviewController;
import com.joeableframework.ecwms.modules.locout.controller.LocoutWaveController;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutLoadFacade;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutPickFacade;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutReviewFacade;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutWaveFacade;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class LocoutExecutionControllerTest {
    private final ILocoutPickFacade pick = mock(ILocoutPickFacade.class);
    private final ILocoutWaveFacade wave = mock(ILocoutWaveFacade.class);
    private final ILocoutReviewFacade review = mock(ILocoutReviewFacade.class);
    private final ILocoutLoadFacade load = mock(ILocoutLoadFacade.class);
    private final MockMvc mvc = standaloneSetup(new LocoutLoadController(load), new LocoutPickController(pick),
            new LocoutWaveController(wave), new LocoutReviewController(review))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void rejectsEmptyOrUnversionedExecutionRequests() throws Exception {
        for (String route : new String[]{"job-wave/create", "job-pick/confirm", "job-review/confirm", "load/confirm"}) {
            mvc.perform(post("/locout/" + route).contentType(MediaType.APPLICATION_JSON).content("""
                    {"warehouseId":"WH","eventKey":"K","items":[{"id":"P"}]}
                    """)).andExpect(jsonPath("$.code").value(4000));
        }
        verifyNoInteractions(wave, pick, review, load);
    }

    @Test
    void acceptsCombinedPickAndPartialLoadingWithFractionalPieces() throws Exception {
        mvc.perform(post("/locout/job-pick/confirm").contentType(MediaType.APPLICATION_JSON).content("""
                {"warehouseId":"WH","eventKey":"K","locoutJobWaveId":"V","sourceBin":"B","targetBin":"R",
                 "barcode":"001","qty":"45","items":[{"id":"1","version":0},{"id":"2","version":2}]}
                """));
        verify(pick).doConfirm(argThat(p -> p.getItems().size() == 2 && "001".equals(p.getBarcode())));
        when(load.doConfirm(any())).thenReturn("L1");
        mvc.perform(post("/locout/load/confirm").contentType(MediaType.APPLICATION_JSON).content("""
                {"warehouseId":"WH","eventKey":"L","selectionMode":"REVIEW","vehicleNo":"A",
                 "items":[{"id":"1","version":0,"piece":"0.04"}]}
                """)).andExpect(jsonPath("$.data").value("L1"));
        verify(load).doConfirm(argThat(p -> p.getSelectionMode() == LoadSelectionEnum.REVIEW
                && p.getItems().getFirst().getPiece().toPlainString().equals("0.04")));
    }
}
