package com.joeableframework.ecwms.modules.cost.facade.impl;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.ChargeScopeEnum;
import com.joeableframework.ecwms.common.enums.CostBasisEnum;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.common.enums.JobModeEnum;
import com.joeableframework.ecwms.common.enums.MinimumCycleEnum;
import com.joeableframework.ecwms.modules.cost.convert.CostContractConvert;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContractRate;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRate;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CostTermsTest {

    @Test
    void rentalMinimumCannotUseTwoCyclesOrMixedEvents() {
        var rate = new CostRate();
        rate.setChargeScope(ChargeScopeEnum.EVENT);
        rate.setCostBasis(CostBasisEnum.GROSS);
        var rent = List.of(CostNodeEnum.STORAGE);
        CostRateFacade.validateScope(rate, rent);
        assertEquals(MinimumCycleEnum.DAILY, rate.getMinimumCycle());
        rate.setChargeScope(ChargeScopeEnum.PERIOD);
        assertThrows(BusinessException.class, () -> CostRateFacade.validateScope(rate, rent));
        rate.setMinimumCycle(null);
        CostRateFacade.validateScope(rate, rent);
        assertEquals(MinimumCycleEnum.PERIOD, rate.getMinimumCycle());
        assertThrows(BusinessException.class, () -> CostRateFacade.validateScope(rate,
                List.of(CostNodeEnum.STORAGE, CostNodeEnum.RECEIVING)));
        rate.setJobMode(JobModeEnum.FORKLIFT);
        assertThrows(BusinessException.class, () -> CostRateFacade.validateScope(rate, rent));
    }

    @Test
    void ticketsAreAlwaysPerJob() {
        var rate = new CostRate();
        rate.setCostBasis(CostBasisEnum.ORDER);
        rate.setChargeScope(ChargeScopeEnum.EVENT);
        var loading = List.of(CostNodeEnum.LOADING);
        assertThrows(BusinessException.class, () -> CostRateFacade.validateScope(rate, loading));
        rate.setChargeScope(ChargeScopeEnum.JOB);
        assertDoesNotThrow(() -> CostRateFacade.validateScope(rate, loading));
    }

    @Test
    void bindingRespectsExclusiveDatesDirectionAndRestrictions() {
        var contract = new CostContract();
        var date = LocalDateTime.of(2026, 8, 1, 0, 0);
        contract.setWarehouseId("warehouse");
        contract.setSysOrgCode("org");
        contract.setCurrencyCode("142");
        contract.setEffectiveStartTime(date);
        contract.setEffectiveEndTime(date.plusMonths(1));
        contract.setIeTag(CostDirectionEnum.INCOME);
        var link = new CostContractRate();
        link.setBonded(false);
        var rate = new CostRate();
        rate.setAuditTime(date.minusMonths(1));
        rate.setEnabled(true);
        rate.setWarehouseId("warehouse");
        rate.setSysOrgCode("org");
        rate.setCurrencyCode("142");
        rate.setIeTag(CostDirectionEnum.INCOME);
        rate.setEffectiveStartTime(date.plusMonths(1));
        assertThrows(BusinessException.class, () -> CostContractFacade.checkRate(contract, link, rate));
        rate.setEffectiveStartTime(date);
        assertDoesNotThrow(() -> CostContractFacade.checkRate(contract, link, rate));
        rate.setBusinessNodes("[\"STORAGE\"]");
        link.setJobMode(JobModeEnum.FORKLIFT);
        assertThrows(BusinessException.class, () -> CostContractFacade.checkRate(contract, link, rate));
        link.setJobMode(null);
        rate.setBonded(true);
        assertThrows(BusinessException.class, () -> CostContractFacade.checkRate(contract, link, rate));
        rate.setBonded(false);
        rate.setIeTag(CostDirectionEnum.EXPENSE);
        assertThrows(BusinessException.class, () -> CostContractFacade.checkRate(contract, link, rate));
    }

    @Test
    void revisionCarriesTermsButNoIdentityApprovalOrAudit() {
        var original = new CostContract();
        original.setCostContractId("prior");
        original.setContractNo("RENT");
        original.setRevisionNo(4);
        original.setVersion(2L);
        original.setFreeDays(7);
        original.setAuditTime(LocalDateTime.now());
        var draft = Mappers.getMapper(CostContractConvert.class).toRevision(original);
        assertEquals("RENT", draft.getContractNo());
        assertEquals(7, draft.getFreeDays());
        assertNull(draft.getCostContractId());
        assertNull(draft.getRevisionNo());
        assertNull(draft.getVersion());
        assertNull(draft.getAuditTime());
    }
}
