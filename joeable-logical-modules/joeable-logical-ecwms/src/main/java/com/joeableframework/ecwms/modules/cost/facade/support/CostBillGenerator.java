package com.joeableframework.ecwms.modules.cost.facade.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CostGenerationEnum;
import com.joeableframework.ecwms.common.enums.CostStatusEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.cost.convert.CostConvert;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CalculateContractParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CalculateResult;
import com.joeableframework.ecwms.modules.cost.domain.entity.Cost;
import com.joeableframework.ecwms.modules.cost.engine.CostAdjustment;
import com.joeableframework.ecwms.modules.cost.engine.CostCalculation;
import com.joeableframework.ecwms.modules.cost.engine.CostQuote;
import com.joeableframework.ecwms.modules.cost.engine.rent.RentVersions;
import com.joeableframework.ecwms.modules.cost.service.ICostItemService;
import com.joeableframework.ecwms.modules.cost.service.ICostService;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/** 一份合同在同一个事务中确认，租金版本和费用快照发生任意错误均回滚。 */
@Component
@RequiredArgsConstructor
public class CostBillGenerator {

    private final CostBillWriter costBillWriter;
    private final CostBillAccess costBillAccess;
    private final CostCalculation calculation;
    private final CostConvert costConvert;
    private final ICostService costService;
    private final ICostItemService costItemService;
    private final StockLedger stockLedger;
    private final RentVersions rentVersions;
    private final DataAccessScope dataAccessScope;
    private final LocnerCountGuard locnerCountGuard;

    @Transactional
    public CalculateResult generate(String warehouseId, CalculateContractParam param) {
        String id = param.getCostContractId();
        var warehouse = costBillAccess.lock(warehouseId, id);
        locnerCountGuard.checkRead(warehouseId);
        String key = "GENERATE/" + id + "/" + param.getEventKey();
        String hash = stockLedger.hash(param);
        var replay = costBillWriter.replay(id, key, hash);
        if (replay != null) {
            return result(replay, true);
        }
        var quote = calculation.preview(id, param.getDate());
        if (!quote.closed()) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "账期未结束，仅允许试算");
        }
        if (!quote.errors().isEmpty()) {
            throw new BusinessException(ResultCode.BUSINESS_RULE_VIOLATION, String.join("、", quote.errors()));
        }
        if (!param.getFingerprint().equals(quote.fingerprint())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT, "合同、费率或业务依据已变化，请重新试算");
        }
        var bill = costBillAccess.normal(id, quote.period());
        if (bill != null && !Objects.equals(bill.getDecimalPlaces(), quote.context().currency().getDecimalPlaces())) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "结算币别精度与历史费用不一致");
        }
        if (bill != null && bill.getCostStatus() != CostStatusEnum.DRAFT) {
            return adjust(warehouse, bill, quote, key, hash);
        }
        if (bill == null) {
            if (quote.lines().isEmpty()) {
                throw new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "当前合同账期内没有应计业务");
            }
            bill = costBillWriter.newBill(quote.context(), quote.period());
        } else if (quote.fingerprint().equals(bill.getCalculationHash())) {
            return result(bill, true);
        } else {
            var automatic = costItemService.listBillItems(bill.getCostId(), false).stream()
                    .filter(row -> row.getGenerationType() != CostGenerationEnum.MANUAL).toList();
            costBillWriter.cancelItems(automatic, "按更新的计费依据重新核算");
        }
        rentVersions.save(quote.rentDays());
        bill.setCalculationHash(quote.fingerprint());
        costBillWriter.save(warehouse, bill, key, hash, quote.lines());
        return result(bill, false);
    }

    private CalculateResult adjust(Warehouse warehouse, Cost original, CostQuote quote, String key, String hash) {
        var adjustments = costService.list(Wrappers.<Cost>lambdaQuery().eq(Cost::getOriginalCostId, original.getCostId())
                .ne(Cost::getCostStatus, CostStatusEnum.VOID)
                .orderByDesc(Cost::getCreateTime, Cost::getCostNo));
        for (var bill : adjustments) {
            dataAccessScope.requireVisible(bill.getSysOrgCode(), bill.getCreateId());
        }
        var latest = adjustments.stream().filter(bill -> bill.getCalculationHash() != null).findFirst().orElse(original);
        if (quote.fingerprint().equals(latest.getCalculationHash())) {
            return result(latest, true);
        }
        if (!dataAccessScope.hasPermission("Ecwms:Cost:Bill:Adjust")) {
            throw new BusinessException(ResultCode.FORBIDDEN, "原费用已审核，请由有调整权限的人员重新核算");
        }
        if (adjustments.stream().anyMatch(bill -> bill.getCostStatus() == CostStatusEnum.DRAFT)) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "请先审核或作废已有差额调整草稿");
        }
        var originals = costItemService.listBillItems(original.getCostId(), false);
        var posted = adjustments.stream().flatMap(bill -> costItemService.listBillItems(bill.getCostId(), false).stream())
                .toList();
        var differences = CostAdjustment.compare(originals, posted, quote.lines());
        rentVersions.save(quote.rentDays());
        if (differences.isEmpty()) {
            return result(latest, true);
        }
        var bill = costConvert.toAdjustment(original);
        bill.setAdjustReason("历史业务依据变化，按重新核算结果调整");
        bill.setCalculationHash(quote.fingerprint());
        var lines = differences.stream().map(diff -> costBillWriter.adjustment(diff.getOriginal(), diff.getReplacement(),
                diff.getDelta(), diff.getPosted(), bill.getAdjustReason())).toList();
        costBillWriter.save(warehouse, bill, key, hash, lines);
        return result(bill, false);
    }

    private CalculateResult result(Cost bill, boolean existing) {
        var row = costConvert.toResult(bill);
        row.setExisting(existing);
        return row;
    }
}
