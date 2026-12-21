package com.joeableframework.ecwms.modules.cost.engine;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.ChargeScopeEnum;
import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRentDay;
import com.joeableframework.ecwms.modules.cost.engine.rent.RentEngine;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** 试算和生成共享的只读计算。每次确认均重读业务事实并核对摘要。 */
@Component
@RequiredArgsConstructor
public class CostCalculation {

    private final CostCatalog catalog;
    private final LocnerCountGuard locnerCountGuard;
    private final WorkCharges workCharges;
    private final RentEngine rentEngine;
    private final ChargeLineFactory lineFactory;
    private final StockLedger ledger;

    public CostQuote preview(String costContractId, LocalDate date) {
        var context = catalog.require(costContractId);
        locnerCountGuard.checkRead(context.warehouse().getWarehouseId());
        var period = CostPeriod.of(context.contract(), date);
        var lines = new ArrayList<CostLine>();
        var errors = new ArrayList<String>();
        var sources = workCharges.calculate(context, period, lines, errors);
        List<CostRentDay> days = List.of();
        try {
            days = rentEngine.calculate(context, period);
            for (var tariff : context.tariffs()) {
                if (!tariff.supports(CostNodeEnum.STORAGE)) {
                    continue;
                }
                var matched = days.stream().filter(row -> tariff.link().getCostContractRateId()
                        .equals(row.getCostContractRateId())).toList();
                if (tariff.rate().getChargeScope() == ChargeScopeEnum.PERIOD) {
                    rent(context, period, tariff, matched, lines);
                } else {
                    for (var day : matched) {
                        rent(context, period, tariff, List.of(day), lines);
                    }
                }
            }
        } catch (BusinessException ex) {
            errors.add("仓租 " + ex.getMessage());
        }
        BigDecimal total = BigDecimal.ZERO;
        for (var line : lines) {
            var item = line.item();
            if (item.getCostValue().precision() - item.getCostValue().scale() > 12) {
                errors.add(item.getCostRateCode().getLabel() + " 计费数量超出可存储范围");
            }
            total = total.add(item.getAmount());
        }
        CostProgress.checkAmount(total);
        boolean closed = !LocalDate.now(ZoneId.of(context.warehouse().getTimeZone())).isBefore(period.end());
        // 日依据只纳入稳定摘要，排除试算时刻、入库时分配的主键与版本号。
        var evidence = lines.stream().map(line -> List.of(line.item(), line.snapshot())).toList();
        var fingerprint = ledger.hash(List.of(context.contract(), context.candidates(), context.warehouse().getTimeZone(),
                context.currency().getDecimalPlaces(), period, evidence, days.stream().map(CostRentDay::getCalculationHash).toList()));
        return new CostQuote(context, period, closed, fingerprint, lines, days, errors, sources);
    }

    private void rent(CostContext context, CostPeriod period, CostTariff tariff, List<CostRentDay> days,
                      List<CostLine> lines) {
        var value = days.stream().map(CostRentDay::getCostValue).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (value.signum() == 0) {
            return;
        }
        boolean daily = tariff.rate().getChargeScope() == ChargeScopeEnum.EVENT;
        String object = daily ? days.getFirst().getRentDate().toString() : period.start().toString();
        var facts = days.stream().map(day -> new DayValue(day.getRentDate(), day.getCostValue(), day.getCalculationHash())).toList();
        var line = lineFactory.price(context, period, tariff, CostNodeEnum.STORAGE, object, value, facts, days);
        line.item().setCostTime(days.getLast().getRentDate().atStartOfDay());
        lines.add(line);
    }

    private record DayValue(LocalDate date, BigDecimal value, String hash) {
    }
}
