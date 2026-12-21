package com.joeableframework.ecwms.modules.cost.controller;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractActionParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateSimulateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostContractPeriod;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostRateDetail;
import com.joeableframework.ecwms.modules.cost.facade.ICostContractFacade;
import com.joeableframework.ecwms.modules.cost.facade.ICostRateFacade;
import com.joeableframework.security.annotation.HasPermission;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class CostTermsControllerTest {

    private final ICostRateFacade rates = mock(ICostRateFacade.class);
    private final ICostContractFacade contracts = mock(ICostContractFacade.class);
    private final MockMvc mvc = standaloneSetup(new CostRateController(rates), new CostContractController(contracts))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void bindsOrderedTiersAndZeroPrice() throws Exception {
        when(rates.doCreate(any())).thenReturn(R.ok("rate"));
        mvc.perform(post("/cost/rate/create").contentType(MediaType.APPLICATION_JSON).content("""
                {"rateNo":"R1","rateName":"仓租","warehouseId":"W","currencyCode":"142","ieTag":1,
                 "effectiveStartTime":"2026-02-01","enabled":true,"costRateCode":"RENT","costBasis":"GROSS",
                 "costUnit":"070","chargeScope":"EVENT","formulaCode":"PROGRESSIVE","businessNodes":["STORAGE"],
                 "ranges":[{"rangeStart":"0","rangeEnd":"10","price":"0"},{"rangeStart":10,"price":"3.000001"}]}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.data").value("rate"));
        verify(rates).doCreate(argThat(p -> p.getBusinessNodes().equals(List.of(CostNodeEnum.STORAGE))
                && p.getRanges().getFirst().getPrice().signum() == 0
                && p.getRanges().getLast().getPrice().toPlainString().equals("3.000001")));
    }

    @Test
    void bindsExpenseTermsAndOptionalRestrictions() throws Exception {
        when(contracts.doCreate(any())).thenReturn(R.ok("contract"));
        mvc.perform(post("/cost/contract/create").contentType(MediaType.APPLICATION_JSON).content("""
                {"contractNo":"C1","contractName":"新合同","warehouseId":"W","currencyCode":"142","ieTag":-1,
                 "effectiveStartTime":"2026-02-01","enabled":false,"costCustomerId":"A","entrusterId":"E",
                 "serviceRole":"LOADER","freeDays":0,"rentStart":"RECEIPT","rentMethod":"CLOSING","settlementDay":31,
                 "rates":[{"costRateId":"R1","ratePriority":0,"enabled":true,"bonded":false}]}
                """)).andExpect(jsonPath("$.code").value(0));
        verify(contracts).doCreate(argThat(p -> p.getIeTag() == CostDirectionEnum.EXPENSE
                && p.getSettlementDay() == 31 && !p.getEnabled() && !p.getRates().getFirst().getBonded()));
    }

    @Test
    void rejectsStaleWriteWithoutVersionAndNegativeInputBeforeFacade() throws Exception {
        mvc.perform(post("/cost/contract/revise").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"costContractId\":\"contract\"}"))
                .andExpect(jsonPath("$.code").value(4000));
        mvc.perform(post("/cost/rate/simulate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"costRateId\":\"rate\",\"version\":0,\"value\":-1}"))
                .andExpect(jsonPath("$.code").value(4000));
        verifyNoInteractions(rates, contracts);
    }

    @Test
    void returnsExactPriceAndPeriodBoundary() throws Exception {
        var dto = new CostRateDetail();
        dto.setPrice(new BigDecimal("999999999999.999999"));
        when(rates.doGetById("R")).thenReturn(R.ok(dto));
        mvc.perform(get("/cost/rate/get-by-id").param("costRateId", "R"))
                .andExpect(jsonPath("$.data.price").value("999999999999.999999"));
        var start = LocalDate.of(2026, 1, 26);
        var period = new CostContractPeriod();
        period.setStart(start);
        period.setEnd(start.plusMonths(1));
        period.setClosed(false);
        when(contracts.doPeriods("C", start)).thenReturn(R.ok(period));
        mvc.perform(get("/cost/contract/periods").param("costContractId", "C").param("date", start.toString()))
                .andExpect(jsonPath("$.data.closed").value(false));
        verify(contracts).doPeriods("C", start);
    }

    @Test
    void writesAndPricingUseSeparatePermissions() throws Exception {
        assertEquals("Ecwms:Cost:Rate:Simulate", CostRateController.class.getMethod("doSimulate",
                CostRateSimulateParam.class)
                .getAnnotation(HasPermission.class).value());
        assertEquals("Ecwms:Cost:Contract:Revise", CostContractController.class.getMethod("doRevise",
                CostContractActionParam.class)
                .getAnnotation(HasPermission.class).value());
    }
}
