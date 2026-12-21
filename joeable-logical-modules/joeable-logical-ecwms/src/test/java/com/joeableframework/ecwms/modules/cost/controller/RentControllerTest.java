package com.joeableframework.ecwms.modules.cost.controller;

import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.RentRow;
import com.joeableframework.ecwms.modules.cost.facade.IRentFacade;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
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

class RentControllerTest {

    private final IRentFacade facade = mock(IRentFacade.class);
    private final MockMvc mvc = standaloneSetup(new RentController(facade))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void bindsContractAndLocalBusinessDate() throws Exception {
        var day = new RentRow();
        day.setCostValue(BigDecimal.TEN);
        when(facade.doPreview(any())).thenReturn(List.of(day));
        mvc.perform(post("/cost/rent/preview").contentType(MediaType.APPLICATION_JSON).content("""
                {"costContractId":"contract","date":"2024-01-26"}
                """)).andExpect(jsonPath("$.data[0].costValue").value(10));
        verify(facade).doPreview(argThat(param -> param.getCostContractId().equals("contract")
                && param.getDate().equals(LocalDate.of(2024, 1, 26))));
        mvc.perform(get("/cost/rent/detail").param("costRentDayId", "stored"))
                .andExpect(jsonPath("$.code").value(0));
        verify(facade).doDetail("stored");
    }

    @Test
    void rejectsReplayWithoutContractOrDate() throws Exception {
        mvc.perform(post("/cost/rent/recalculate").contentType(MediaType.APPLICATION_JSON).content("""
                {"costContractId":""}
                """)).andExpect(jsonPath("$.code").value(4000));
        verifyNoInteractions(facade);
    }
}
