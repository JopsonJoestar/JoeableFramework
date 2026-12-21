package com.joeableframework.ecwms.modules.cost.engine.rent;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CostBasisEnum;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRentDay;
import com.joeableframework.ecwms.modules.cost.engine.ContractMatch;
import com.joeableframework.ecwms.modules.cost.engine.CostContext;
import com.joeableframework.ecwms.modules.cost.engine.CostMeasure;
import com.joeableframework.ecwms.modules.cost.engine.CostPeriod;
import com.joeableframework.ecwms.modules.cost.engine.CostTariff;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRentMovement;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import com.joeableframework.ecwms.modules.stock.service.IStockEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** 仅重放业务事实，历史补录和冲销自动回到实际业务日。日依据由出单事务统一追加。 */
@Component
@RequiredArgsConstructor
public class RentEngine {

    private final IStockEventService stockEventService;
    private final LocnerCountGuard locnerCountGuard;
    private final CostMeasure costMeasure;
    private final StockLedger stockLedger;
    private final JsonMapper jsonMapper;

    public List<CostRentDay> calculate(CostContext context, CostPeriod period) {
        var tariffs = context.tariffs().stream().filter(tariff -> tariff.supports(CostNodeEnum.STORAGE))
                .sorted(Comparator.comparing(it -> it.link().getCostContractRateId())).toList();
        if (tariffs.isEmpty()) {
            return List.of();
        }
        var contract = context.contract();
        locnerCountGuard.checkRead(contract.getWarehouseId());
        if (contract.getIeTag() == CostDirectionEnum.EXPENSE) {
            throw new BusinessException(ResultCode.BUSINESS_RULE_VIOLATION,
                    "库存流水没有实际仓储服务商记录，支出仓租请核实服务商后手工补录");
        }
        if (contract.getRentMethod() == null || contract.getFreeDays() == null || contract.getRentStart() == null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请在合同中配置仓租方式和免租条件");
        }
        var cutoff = LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
        var zone = ZoneId.of(context.warehouse().getTimeZone());
        var today = cutoff.atZone(ZoneId.systemDefault()).withZoneSameInstant(zone).toLocalDate();
        boolean pallets = tariffs.stream().anyMatch(it -> it.rate().getCostBasis() == CostBasisEnum.PALLET);
        var changes = stockEventService.listRentMovements(contract.getWarehouseId(), contract.getEntrusterId(),
                contract.getShipperId(), cutoff, pallets);
        var balances = new TreeMap<String, RentStock>();
        var timeline = timeline(changes, zone, period, balances, pallets);
        var results = new ArrayList<CostRentDay>();
        var billing = new ArrayList<RentDay>();
        var periodEnd = CostPeriod.of(contract, period.start()).end();
        for (var date = period.start(); date.isBefore(period.end()) && !date.isAfter(today); date = date.plusDays(1)) {
            var events = timeline.getOrDefault(date, List.of());
            for (var event : events) {
                for (var movement : event) {
                    balances.computeIfAbsent(movement.getStockOriginId(), key -> new RentStock(movement));
                }
            }
            var days = open(context, tariffs, date, balances, zone);
            for (var event : events) {
                var time = businessTime(event.getFirst(), zone);
                for (var movement : event) {
                    var stock = balances.get(movement.getStockOriginId());
                    stock.apply(movement, pallets);
                    for (var day : days) {
                        day.record(time, movement, stock);
                    }
                }
                days.forEach(RentDay::finishEvent);
            }
            days.forEach(RentDay::close);
            billing.addAll(days);
            balances.values().removeIf(RentStock::depleted);
            var next = date.plusDays(1);
            if (next.equals(periodEnd) || next.equals(period.end()) || date.equals(today)) {
                price(tariffs, billing, context.currency().getDecimalPlaces());
                for (var day : billing) {
                    var row = day.getRow();
                    row.setBasisSnapshot(jsonMapper.writeValueAsString(day.getBasis()));
                    // 摘要仅含计费事实与价格，排除运行时刻、仓租版本、主键及审计字段。
                    row.setCalculationHash(stockLedger.hash(row));
                    row.setCutoffTime(cutoff);
                    results.add(row);
                }
                billing.clear();
                if (next.isBefore(period.end()) && !date.equals(today)) {
                    periodEnd = CostPeriod.of(contract, next).end();
                }
            }
        }
        return results;
    }

    private Map<LocalDate, List<List<StockRentMovement>>> timeline(
            List<StockRentMovement> changes, ZoneId zone, CostPeriod period, Map<String, RentStock> balances, boolean pallets) {
        var events = changes.stream().collect(Collectors.groupingBy(
                StockRentMovement::getStockEventId, LinkedHashMap::new, Collectors.toList()));
        var ordered = events.values().stream().sorted(Comparator.comparing(it -> businessTime(it.getFirst(), zone))).toList();
        var days = new HashMap<LocalDate, List<List<StockRentMovement>>>();
        for (var event : ordered) {
            var date = businessTime(event.getFirst(), zone).toLocalDate();
            if (date.isBefore(period.start())) {
                for (var movement : event) {
                    balances.computeIfAbsent(movement.getStockOriginId(), key -> new RentStock(movement)).apply(movement, pallets);
                }
            } else if (date.isBefore(period.end())) {
                days.computeIfAbsent(date, key -> new ArrayList<>()).add(event);
            }
        }
        balances.values().removeIf(RentStock::depleted);
        return days;
    }

    private LocalDateTime businessTime(StockRentMovement movement, ZoneId zone) {
        return switch (movement.getChangeType()) {
            case LOAD -> {
                if (movement.getLoadTime() == null) {
                    throw new BusinessException(ResultCode.INVALID_REFERENCE,
                            "库存事件 " + movement.getStockEventId() + " 缺少实际装车时间");
                }
                yield movement.getLoadTime();
            }
            case RECEIVE -> receivedAt(movement, zone);
            default -> movement.getEventTime().atZone(ZoneId.systemDefault()).withZoneSameInstant(zone).toLocalDateTime();
        };
    }

    private LocalDateTime receivedAt(StockRentMovement origin, ZoneId zone) {
        if (origin.getReceiveTime() == null) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "库存来源 " + origin.getStockOriginId() + " 缺少首次入库时间");
        }
        return origin.getReceiveTime().atZone(ZoneId.systemDefault()).withZoneSameInstant(zone).toLocalDateTime();
    }

    private List<RentDay> open(CostContext context, List<CostTariff> tariffs, LocalDate date,
                               Map<String, RentStock> balances, ZoneId zone) {
        var days = new LinkedHashMap<String, RentDay>();
        for (var tariff : tariffs) {
            var rate = tariff.rate();
            if (!date.atStartOfDay().isBefore(rate.getEffectiveStartTime())
                    && (rate.getEffectiveEndTime() == null || date.atStartOfDay().isBefore(rate.getEffectiveEndTime()))) {
                days.put(tariff.link().getCostContractRateId(), new RentDay(context, tariff, date, costMeasure));
            }
        }
        for (var stock : balances.values()) {
            var origin = stock.getOrigin();
            var selected = ContractMatch.select(context, CostNodeEnum.STORAGE, date.atStartOfDay(), origin.getShipperId(),
                    origin.getSkuCostType(), origin.getBonded(), null, null);
            for (var tariff : selected) {
                days.get(tariff.link().getCostContractRateId()).register(stock, receivedAt(origin, zone));
            }
        }
        days.values().forEach(RentDay::open);
        return List.copyOf(days.values());
    }

    private void price(List<CostTariff> tariffs, List<RentDay> days, int decimalPlaces) {
        var groups = days.stream().collect(Collectors.groupingBy(it -> it.getRow().getCostContractRateId()));
        for (var tariff : tariffs) {
            var rows = groups.get(tariff.link().getCostContractRateId());
            if (rows == null) {
                continue;
            }
            if (rows.getFirst().getBasis().getPeriodPricing()) {
                var total = rows.stream().map(it -> it.getRow().getCostValue()).reduce(BigDecimal.ZERO, BigDecimal::add);
                rows.getLast().price(tariff, total, decimalPlaces);
            } else {
                rows.forEach(day -> day.price(tariff, day.getRow().getCostValue(), decimalPlaces));
            }
        }
    }
}
