package com.joeableframework.ecwms.modules.basedata;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.modules.basedata.controller.CustomerController;
import com.joeableframework.ecwms.modules.basedata.controller.VehicleController;
import com.joeableframework.ecwms.modules.basedata.facade.ICustomerFacade;
import com.joeableframework.ecwms.modules.basedata.facade.IVehicleFacade;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class PartnerControllerTest {

    private final ICustomerFacade customers = mock(ICustomerFacade.class);
    private final IVehicleFacade vehicles = mock(IVehicleFacade.class);
    private final MockMvc mvc = standaloneSetup(new CustomerController(customers), new VehicleController(vehicles))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void createsCustomerWithRolesContactsAndOwnGoods() throws Exception {
        when(customers.doCreate(any())).thenReturn(R.ok("id"));
        mvc.perform(post("/basedata/customer/create").contentType(MediaType.APPLICATION_JSON).content("""
                {"customerCode":"00aB","customerName":"测试","customerTypes":["ENTRUSTER","SHIPPER"],
                "sysOrgId":"org","contacts":[{"contactName":"联系人","email":"user@example.org"}],
                "relations":[{"own":true,"customerType":"SHIPPER"}]}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.data").value("id"));
        verify(customers).doCreate(argThat(param -> param.getCustomerCode().equals("00aB")
                && param.getCustomerTypes().contains(CustomerTypeEnum.ENTRUSTER)
                && param.getRelations().getFirst().getOwn()));
    }

    @Test
    void rejectsInvalidEmailAndMissingRolesBeforeWriting() throws Exception {
        mvc.perform(post("/basedata/customer/create").contentType(MediaType.APPLICATION_JSON).content("""
                {"customerCode":"01","customerName":"测试","customerTypes":["CARRIER"],
                "sysOrgId":"org","contacts":[{"contactName":"甲","email":"bad"}]}
                """)).andExpect(jsonPath("$.code").value(4000));
        mvc.perform(post("/basedata/customer/create").contentType(MediaType.APPLICATION_JSON).content("""
                {"customerCode":"01","customerName":"测试","customerTypes":[],"sysOrgId":"org"}
                """)).andExpect(jsonPath("$.code").value(4000));
        verifyNoInteractions(customers);
    }

    @Test
    void requiresNonnegativeVehicleWeightAndVersion() throws Exception {
        mvc.perform(post("/basedata/vehicle/create").contentType(MediaType.APPLICATION_JSON).content("""
                {"vehicleNo":"A123","vehicleType":"GENERAL","vehicleWeight":-1,"weightUnit":"001"}
                """)).andExpect(jsonPath("$.code").value(4000));
        mvc.perform(post("/basedata/vehicle/enabled").contentType(MediaType.APPLICATION_JSON).content("""
                {"vehicleId":"v","enabled":false}
                """)).andExpect(jsonPath("$.code").value(4000));
        verifyNoInteractions(vehicles);
    }

    @Test
    void acceptsFalseAndVersionZero() throws Exception {
        when(vehicles.doEnabledById(any())).thenReturn(R.ok(false));
        mvc.perform(post("/basedata/vehicle/enabled").contentType(MediaType.APPLICATION_JSON).content("""
                {"vehicleId":"v","version":0,"enabled":false}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.data").value(false));
    }
}
