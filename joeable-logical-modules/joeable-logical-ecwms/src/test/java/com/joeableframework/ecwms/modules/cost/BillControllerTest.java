package com.joeableframework.ecwms.modules.cost;

import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.ecwms.modules.cost.controller.BillController;
import com.joeableframework.ecwms.modules.cost.controller.CalculateController;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillAdjustParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillManualParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CalculateGenerateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CalculateResult;
import com.joeableframework.ecwms.modules.cost.facade.IBillFacade;
import com.joeableframework.ecwms.modules.cost.facade.ICalculateFacade;
import com.joeableframework.security.annotation.HasPermission;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class BillControllerTest {
    private final IBillFacade bills = mock(IBillFacade.class);
    private final ICalculateFacade calculation = mock(ICalculateFacade.class);
    private final MockMvc mvc = standaloneSetup(new BillController(bills), new CalculateController(calculation))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void writeActionsUseDistinctPermissionCodes() throws Exception {
        assertThat(CalculateController.class.getMethod("doGenerate", CalculateGenerateParam.class)
                .getAnnotation(HasPermission.class).value()).isEqualTo("Ecwms:Cost:Calculate:Generate");
        assertThat(BillController.class.getMethod("doAdjust", BillAdjustParam.class)
                .getAnnotation(HasPermission.class).value()).isEqualTo("Ecwms:Cost:Bill:Adjust");
        assertThat(BillController.class.getMethod("doManual", BillManualParam.class)
                .getAnnotation(HasPermission.class).value()).isEqualTo("Ecwms:Cost:Bill:Manual");
    }

    @Test
    void missingFingerprintVersionOrReasonNeverReachesBusinessWrites() throws Exception {
        mvc.perform(post("/cost/calculate/generate").contentType(MediaType.APPLICATION_JSON).content("""
                {"warehouseId":"W","contracts":[{"costContractId":"C","date":"2026-01-01","eventKey":"K"}]}
                """)).andExpect(jsonPath("$.code").value(4000));
        mvc.perform(post("/cost/bill/audit").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"warehouseId":"W","costId":"B"}
                        """)).andExpect(jsonPath("$.code").value(4000));
        mvc.perform(post("/cost/bill/manual").contentType(MediaType.APPLICATION_JSON).content("""
                {"warehouseId":"W","costContractId":"C","eventKey":"K","date":"2026-01-01",
                 "costRateCode":"OTHER","costBasis":"QUANTITY","businessNode":"OTHER","costValue":2,
                 "amount":5,"remark":"服务记录"}
                """)).andExpect(jsonPath("$.code").value(4000));
        verifyNoInteractions(bills, calculation);
    }

    @Test
    void postsOnlyContractIdentityAndFingerprintAndAcceptsNegativeAdjustment() throws Exception {
        var result = new CalculateResult();
        result.setCostId("bill");
        when(calculation.doGenerate(any())).thenReturn(List.of(result));
        mvc.perform(post("/cost/calculate/generate").contentType(MediaType.APPLICATION_JSON).content("""
                {"warehouseId":"W","contracts":[{"costContractId":"C","date":"2026-01-01","eventKey":"K","fingerprint":"F"}]}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.data[0].costId").value("bill"));
        verify(calculation).doGenerate(argThat(p -> "F".equals(p.getContracts().getFirst().getFingerprint())));
        when(bills.doAdjust(any())).thenReturn("adjusted");
        mvc.perform(post("/cost/bill/adjust").contentType(MediaType.APPLICATION_JSON).content("""
                {"warehouseId":"W","eventKey":"adj","costId":"bill","version":3,"costItemId":"L",
                 "adjustAmount":"-30.00","adjustReason":"补录装车记录"}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.data").value("adjusted"));
        verify(bills).doAdjust(argThat(p -> p.getAdjustAmount().toPlainString().equals("-30.00")));
    }
}
