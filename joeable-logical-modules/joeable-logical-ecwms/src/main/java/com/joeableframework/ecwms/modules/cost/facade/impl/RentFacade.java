package com.joeableframework.ecwms.modules.cost.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.cost.convert.CostRentDayConvert;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.RentPageQuery;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.RentPreviewParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.RentBasis;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.RentRow;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRentDay;
import com.joeableframework.ecwms.modules.cost.engine.CostCatalog;
import com.joeableframework.ecwms.modules.cost.engine.CostPeriod;
import com.joeableframework.ecwms.modules.cost.engine.rent.RentEngine;
import com.joeableframework.ecwms.modules.cost.engine.rent.RentVersions;
import com.joeableframework.ecwms.modules.cost.facade.IRentFacade;
import com.joeableframework.ecwms.modules.cost.service.ICostContractService;
import com.joeableframework.ecwms.modules.cost.service.ICostRentDayService;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RentFacade implements IRentFacade {

    private final CostCatalog costCatalog;
    private final CostRentDayConvert costRentDayConvert;
    private final ICostRentDayService costRentDayService;
    private final ICostContractService costContractService;
    private final DataAccessScope dataAccessScope;
    private final LocnerCountGuard locnerCountGuard;
    private final RentEngine rentEngine;
    private final RentVersions rentVersions;
    private final JsonMapper jsonMapper;

    @Override
    public PageResult<RentRow> doPageGrid(RentPageQuery query) {
        var contract = visibleContract(query.getCostContractId());
        return costRentDayService.listPage(query, CostPeriod.of(contract, query.getDate()));
    }

    @Override
    public RentRow doDetail(String costRentDayId) {
        var day = costRentDayService.getOptById(costRentDayId)
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE, "仓租日依据不存在"));
        dataAccessScope.requireVisible(day.getSysOrgCode(), day.getCreateId());
        var basis = jsonMapper.readValue(day.getBasisSnapshot(), RentBasis.class);
        var contract = visibleContract(basis.getCostContractId());
        if (!day.getWarehouseId().equals(contract.getWarehouseId()) || !day.getSysOrgCode().equals(contract.getSysOrgCode())) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "仓租日依据与合同归属不一致");
        }
        return costRentDayConvert.toRow(day, basis);
    }

    private CostContract visibleContract(String id) {
        var contract = costContractService.getOptById(id)
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE, "合同不存在"));
        dataAccessScope.requireVisible(contract.getSysOrgCode(), contract.getCreateId());
        var warehouse = dataAccessScope.visibleWarehouse(contract.getWarehouseId());
        if (!warehouse.getSysOrgCode().equals(contract.getSysOrgCode())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        locnerCountGuard.checkRead(contract.getWarehouseId());
        return contract;
    }

    @Override
    public List<RentRow> doPreview(RentPreviewParam param) {
        var context = costCatalog.require(param.getCostContractId());
        return compare(rentEngine.calculate(context, CostPeriod.of(context.contract(), param.getDate())));
    }

    /** 从所选账期向前读取期初来源，逐期重放至最后已核算日。差异须回到费用工作台确认。 */
    @Override
    public List<RentRow> doRecalculate(RentPreviewParam param) {
        var context = costCatalog.require(param.getCostContractId());
        var contract = context.contract();
        var period = CostPeriod.of(contract, param.getDate());
        var last = costRentDayService.getLastDate(param.getCostContractId());
        if (contract.getEffectiveEndTime() != null && last != null && !last.isBefore(contract.getEffectiveEndTime().toLocalDate())) {
            last = contract.getEffectiveEndTime().toLocalDate().minusDays(1);
        }
        if (last != null && !period.end().isAfter(last)) {
            period = new CostPeriod(period.start(), CostPeriod.of(contract, last).end());
        }
        return compare(rentEngine.calculate(context, period));
    }

    private List<RentRow> compare(List<CostRentDay> days) {
        boolean detail = dataAccessScope.hasPermission("Ecwms:Cost:Rent:Detail");
        var latest = rentVersions.latest(days);
        return days.stream().map(day -> {
            var basis = jsonMapper.readValue(day.getBasisSnapshot(), RentBasis.class);
            var row = costRentDayConvert.toRow(day, basis);
            var previous = latest.getOrDefault(row.getCostContractRateId(), Map.of()).get(row.getRentDate());
            if (previous != null) {
                row.setPreviousValue(previous.getCostValue());
                row.setPreviousAmount(previous.getAmount());
                row.setRevisionNo(previous.getRevisionNo());
                row.setChanged(!previous.getCalculationHash().equals(day.getCalculationHash()));
            }
            if (!detail) {
                row.setBasis(null);
            }
            return row;
        }).toList();
    }
}
