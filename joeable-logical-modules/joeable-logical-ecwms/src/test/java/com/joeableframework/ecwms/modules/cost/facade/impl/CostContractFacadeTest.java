package com.joeableframework.ecwms.modules.cost.facade.impl;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.catalog.PartnerCatalog;
import com.joeableframework.ecwms.modules.basedata.catalog.StandardDataValidator;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractAuditParam;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;
import com.joeableframework.ecwms.modules.cost.service.ICostContractRateService;
import com.joeableframework.ecwms.modules.cost.service.ICostContractService;
import com.joeableframework.ecwms.modules.cost.service.ICostRateService;
import com.joeableframework.ecwms.modules.cost.service.ICostService;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CostContractFacadeTest {

    @Mock private DataAccessScope access;
    @Mock private AuditNameResolver auditNames;
    @Mock private StandardDataValidator standardData;
    @Mock private StockCapacity stockCapacity;
    @Mock private PartnerCatalog partnerCatalog;
    @Mock private ICostContractService contracts;
    @Mock private ICostContractRateService links;
    @Mock private ICostRateService rates;
    @Mock private ICustomerService customers;
    @Mock private ICostService bills;
    @InjectMocks private CostContractFacade facade;

    @Test
    void invisibleContractDoesNotReadPartnerIdentitiesPricesOrHistory() {
        var contract = new CostContract();
        contract.setSysOrgCode("002");
        contract.setCreateId("other");
        when(contracts.getOptById("foreign")).thenReturn(Optional.of(contract));
        doThrow(new BusinessException(ResultCode.FORBIDDEN)).when(access).requireVisible("002", "other");

        var failure = assertThrows(BusinessException.class, () -> facade.doGetById("foreign"));

        assertEquals(ResultCode.FORBIDDEN, failure.getResultCode());
        verifyNoInteractions(customers, links, rates, bills);
        verify(contracts, never()).listRevisions(any());
    }

    @Test
    void billedPeriodCannotBeTruncatedWhenApprovingRevision() {
        var warehouse = new Warehouse();
        warehouse.setSysOrgCode("001");
        var prior = new CostContract();
        prior.setCostContractId("prior");
        prior.setEffectiveStartTime(LocalDateTime.of(2026, 1, 1, 0, 0));
        var revision = new CostContract();
        revision.setCostContractId("next");
        revision.setContractNo("QA8");
        revision.setRevisionNo(2);
        revision.setSysOrgCode("001");
        revision.setWarehouseId("warehouse");
        revision.setIeTag(CostDirectionEnum.INCOME);
        revision.setCostCustomerId("client");
        revision.setEntrusterId("client");
        revision.setEffectiveStartTime(LocalDateTime.of(2026, 2, 10, 0, 0));
        revision.setVersion(3L);
        when(contracts.getOptById("next")).thenReturn(Optional.of(revision));
        when(stockCapacity.lockWarehouse("warehouse")).thenReturn(warehouse);
        when(contracts.lock("next")).thenReturn(revision);
        when(contracts.getPreviousForUpdate("QA8", 2)).thenReturn(prior);
        when(bills.exists(any())).thenReturn(true);
        var request = new CostContractAuditParam();
        request.setCostContractId("next");
        request.setVersion(3L);
        request.setAudit(true);

        var failure = assertThrows(BusinessException.class, () -> facade.doAuditById(request));

        assertEquals(ResultCode.RESOURCE_CONFLICT, failure.getResultCode());
        verify(contracts, never()).updateEndById(any(), any());
        verify(contracts, never()).updateAuditById(any(), any(), any());
    }
}
