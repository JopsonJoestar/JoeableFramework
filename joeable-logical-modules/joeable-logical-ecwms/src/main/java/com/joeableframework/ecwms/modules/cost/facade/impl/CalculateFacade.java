package com.joeableframework.ecwms.modules.cost.facade.impl;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.cost.convert.CostConvert;
import com.joeableframework.ecwms.modules.cost.convert.CostItemConvert;
import com.joeableframework.ecwms.modules.cost.convert.CostItemRateConvert;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CalculateGenerateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CalculatePreviewParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CalculateLine;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CalculatePreview;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CalculateResult;
import com.joeableframework.ecwms.modules.cost.engine.CostCalculation;
import com.joeableframework.ecwms.modules.cost.facade.ICalculateFacade;
import com.joeableframework.ecwms.modules.cost.facade.support.CostBillAccess;
import com.joeableframework.ecwms.modules.cost.facade.support.CostBillGenerator;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CalculateFacade implements ICalculateFacade {
    private final CostCalculation costCalculation;
    private final CostBillAccess costBillAccess;
    private final CostBillGenerator costBillGenerator;
    private final CostConvert costConvert;
    private final CostItemConvert costItemConvert;
    private final CostItemRateConvert costItemRateConvert;
    private final LocnerCountGuard locnerCountGuard;

    @Override
    public List<CalculatePreview> doPreview(CalculatePreviewParam param) {
        locnerCountGuard.checkRead(param.getWarehouseId());
        List<CalculatePreview> results = new ArrayList<>();
        for (var id : param.getCostContractIds().stream().distinct().toList()) {
            try {
                var quote = costCalculation.preview(id, param.getDate());
                var contract = quote.context().contract();
                if (!param.getWarehouseId().equals(contract.getWarehouseId())) {
                    throw new BusinessException(ResultCode.INVALID_ARGUMENT, "合同不属于当前仓库");
                }
                var row = costConvert.toPreview(contract);
                row.setStart(quote.period().start());
                row.setEnd(quote.period().end());
                row.setErrors(quote.errors());
                row.setSources(quote.sources());
                row.setClosed(quote.closed());
                row.setFingerprint(quote.fingerprint());
                row.setRentDays(quote.rentDays().stream().map(day -> day.getRentDate()).distinct().count());
                var existing = costBillAccess.normal(id, quote.period());
                if (existing != null) {
                    row.setCostNo(existing.getCostNo());
                    row.setCostStatus(existing.getCostStatus());
                }
                row.setLines(quote.lines().stream().map(line -> {
                    var detail = new CalculateLine();
                    detail.setItem(costItemConvert.toRow(line.item()));
                    detail.setTrace(costItemRateConvert.toTrace(line.snapshot(), line.item().getSourceJson()));
                    return detail;
                }).toList());
                row.setTotal(quote.lines().stream().map(line -> line.item().getAmount())
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
                results.add(row);
            } catch (RuntimeException ex) {
                var row = new CalculatePreview();
                row.setCostContractId(id);
                row.setErrors(List.of(failure(ex)));
                row.setSources(List.of());
                row.setLines(List.of());
                results.add(row);
            }
        }
        return results;
    }

    @Override
    public List<CalculateResult> doGenerate(CalculateGenerateParam param) {
        List<CalculateResult> results = new ArrayList<>();
        for (var request : param.getContracts()) {
            // 在独立事务代理返回后处理单个失败，绝不在事务中吞掉异常。
            try {
                results.add(costBillGenerator.generate(param.getWarehouseId(), request));
            } catch (RuntimeException ex) {
                var row = new CalculateResult();
                row.setCostContractId(request.getCostContractId());
                row.setError(failure(ex));
                results.add(row);
            }
        }
        return results;
    }

    private String failure(RuntimeException ex) {
        if (ex instanceof BusinessException business) {
            return business.getMessage();
        }
        log.error("合同核算失败", ex);
        return "本合同核算异常，请检查计费依据后重试";
    }
}
