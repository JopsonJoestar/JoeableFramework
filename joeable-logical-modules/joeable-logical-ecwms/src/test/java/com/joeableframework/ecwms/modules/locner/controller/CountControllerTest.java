package com.joeableframework.ecwms.modules.locner.controller;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.ecwms.common.enums.LocnerCountStatusEnum;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.LocnerCountDetail;
import com.joeableframework.ecwms.modules.locner.facade.ILocnerCountFacade;
import com.joeableframework.ecwms.modules.pda.controller.PdaCountController;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class CountControllerTest {

    private final ILocnerCountFacade facade = mock(ILocnerCountFacade.class);
    private final MockMvc mvc = standaloneSetup(new LocnerCountController(facade), new PdaCountController(facade))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void explicitZeroIsAcceptedOnBothSurfaces() throws Exception {
        var reply = new LocnerCountDetail();
        reply.setLocnerCountStatus(LocnerCountStatusEnum.PLANNED);
        when(facade.doRecord(any())).thenReturn(R.ok(reply));
        for (String path : List.of("/locner/count/record", "/pda/count/record")) {
            mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("""
                    {"locnerCountId":"count","version":0,"requestKey":"first","items":[{"countGroupId":"group","qty":0}]}
                    """)).andExpect(jsonPath("$.data.locnerCountStatus").value(10));
        }
        verify(facade, times(2)).doRecord(argThat(record -> record.getItems().getFirst().getQty().signum() == 0
                && record.getVersion() == 0 && "first".equals(record.getRequestKey())));
    }

    @Test
    void missingNegativeAndExcessPrecisionReadingsAreNotZero() throws Exception {
        for (String value : List.of("null", "-1", "0.0000001")) {
            mvc.perform(post("/pda/count/record").contentType(MediaType.APPLICATION_JSON).content("""
                    {"locnerCountId":"count","version":3,"requestKey":"try","items":[{"countGroupId":"group","qty":%s}]}
                    """.formatted(value))).andExpect(jsonPath("$.code").value(4000));
        }
        verifyNoInteractions(facade);
    }

    @Test
    void handheldScanPreservesLeadingZeroes() throws Exception {
        when(facade.doDetail("c", "001")).thenReturn(R.ok(new LocnerCountDetail()));
        mvc.perform(get("/pda/count/detail").param("locnerCountId", "c").param("barcode", "001"))
                .andExpect(jsonPath("$.code").value(0));
        verify(facade).doDetail("c", "001");
    }
}
