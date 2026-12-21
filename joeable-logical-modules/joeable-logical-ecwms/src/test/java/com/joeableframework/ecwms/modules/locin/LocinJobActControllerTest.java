package com.joeableframework.ecwms.modules.locin;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.ecwms.modules.locin.controller.LocinJobActController;
import com.joeableframework.ecwms.modules.locin.facade.ILocinJobActFacade;
import com.joeableframework.ecwms.modules.pda.controller.PdaLocinController;
import com.joeableframework.ecwms.modules.pda.facade.IPdaLocinFacade;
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

class LocinJobActControllerTest {

    private final ILocinJobActFacade web = mock(ILocinJobActFacade.class);
    private final IPdaLocinFacade pda = mock(IPdaLocinFacade.class);
    private final MockMvc mvc = standaloneSetup(new LocinJobActController(web), new PdaLocinController(pda))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void bothEndpointsRequireAVersionAndPositiveQuantity() throws Exception {
        for (String path : new String[]{"/pda/locin/receive", "/locin/job-act/receive"}) {
            mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("""
                    {"locinJobId":"job","version":3,"eventKey":"one","wareBinId":"bin",
                    "items":[{"locinJobTaskItemId":"task","qcStatus":"NORMAL","qty":"0"}]}
                    """)).andExpect(jsonPath("$.code").value(4000));
            mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("""
                    {"locinJobId":"job","eventKey":"one","wareBinId":"bin",
                    "items":[{"locinJobTaskItemId":"task","qcStatus":"NORMAL","qty":"1"}]}
                    """)).andExpect(jsonPath("$.code").value(4000));
        }
        verifyNoInteractions(web, pda);
    }

    @Test
    void webAndHandheldAcceptTheSameReceipt() throws Exception {
        when(web.doReceive(any())).thenReturn(R.ok("event"));
        when(pda.doReceive(any())).thenReturn(R.ok("event"));
        for (String path : new String[]{"/pda/locin/receive", "/locin/job-act/receive"}) {
            mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("""
                    {"locinJobId":"job","version":3,"eventKey":"same","wareBinId":"bin",
                    "items":[{"locinJobTaskItemId":"task","qcStatus":"NORMAL","qty":96,"piece":"0.96"},
                             {"locinJobTaskItemId":"task","qcStatus":"DEFECTIVE","qty":4,"piece":"0.04"}]}
                    """)).andExpect(jsonPath("$.data").value("event"));
        }
        verify(pda).doReceive(argThat(param -> param.getEventKey().equals("same") && param.getItems().size() == 2));
        verify(web).doReceive(argThat(param -> param.getItems().getLast().getPiece().toPlainString().equals("0.04")));
    }
}
