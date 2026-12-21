package com.joeableframework.ecwms.modules.cost.facade.support;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.cost.domain.entity.Cost;
import com.joeableframework.ecwms.modules.cost.engine.CostPeriod;
import com.joeableframework.ecwms.modules.cost.service.ICostContractService;
import com.joeableframework.ecwms.modules.cost.service.ICostService;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Objects;

/** 账单可见性、版本及所属合同，写入先锁仓库再锁合同。 */
@Component
@RequiredArgsConstructor
public class CostBillAccess {

    private final StockCapacity stockCapacity;
    private final DataAccessScope dataAccessScope;
    private final ICostContractService costContractService;
    private final ICostService costService;

    public Warehouse lock(String warehouseId, String contractId) {
        var warehouse = stockCapacity.lockWarehouse(warehouseId);
        var contract = costContractService.lock(contractId);
        if (!warehouseId.equals(contract.getWarehouseId())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "合同不属于当前仓库");
        }
        dataAccessScope.requireVisible(contract.getSysOrgCode(), contract.getCreateId());
        return warehouse;
    }

    public Cost visible(String costId) {
        var bill = costService.getOptById(costId).orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        dataAccessScope.requireVisible(bill.getSysOrgCode(), bill.getCreateId());
        return bill;
    }

    public Cost current(String warehouseId, String costId, Long version) {
        var bill = visible(costId);
        if (!warehouseId.equals(bill.getWarehouseId()) || !Objects.equals(version, bill.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return bill;
    }

    public Cost normal(String contractId, CostPeriod period) {
        var bill = costService.getNormalBill(contractId, period.start().atStartOfDay(), period.end().atStartOfDay())
                .orElse(null);
        if (bill != null) {
            dataAccessScope.requireVisible(bill.getSysOrgCode(), bill.getCreateId());
        }
        return bill;
    }
}
