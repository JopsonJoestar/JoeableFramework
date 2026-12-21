package com.joeableframework.ecwms.modules.cost.engine.rent;

import com.joeableframework.ecwms.common.enums.ChargeScopeEnum;
import com.joeableframework.ecwms.common.enums.CostBasisEnum;
import com.joeableframework.ecwms.common.enums.MinimumCycleEnum;
import com.joeableframework.ecwms.common.enums.RentStartEnum;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.RentBasis;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.RentEvent;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.RentMovement;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.RentSource;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRentDay;
import com.joeableframework.ecwms.modules.cost.engine.CostContext;
import com.joeableframework.ecwms.modules.cost.engine.CostMeasure;
import com.joeableframework.ecwms.modules.cost.engine.CostTariff;
import com.joeableframework.ecwms.modules.cost.engine.pricing.CostPriceEngine;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRentMovement;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static java.math.BigDecimal.ZERO;

/** 一条合同费率、一个仓库日。先合并一次执行的所有来源，再观察库存和峰值。 */
final class RentDay {

    @Getter
    private final CostRentDay row = new CostRentDay();
    @Getter
    private final RentBasis basis = new RentBasis();
    private final CostMeasure measure;
    private final Map<String, RentSource> sources = new LinkedHashMap<>();
    private final Map<String, Integer> pallets = new HashMap<>();
    private final Map<String, Integer> billablePallets = new HashMap<>();
    private final Map<String, Integer> previousPallets = new HashMap<>();
    private BigDecimal physical = ZERO;
    private BigDecimal billable = ZERO;
    private RentEvent event;
    private BigDecimal beforeEvent;
    private BigDecimal additions;

    RentDay(CostContext context, CostTariff tariff, LocalDate date, CostMeasure measure) {
        this.measure = measure;
        var contract = context.contract();
        var rate = tariff.rate();
        row.setCostContractRateId(tariff.link().getCostContractRateId());
        row.setWarehouseId(contract.getWarehouseId());
        row.setSysOrgCode(contract.getSysOrgCode());
        row.setTimeZone(context.warehouse().getTimeZone());
        row.setRentDate(date);
        row.setRentMethod(contract.getRentMethod());
        row.setCostBasis(rate.getCostBasis());
        row.setCostUnit(rate.getCostUnit());
        row.setInboundValue(ZERO);
        row.setOutboundValue(ZERO);
        row.setGainValue(ZERO);
        row.setLossValue(ZERO);
        row.setPalletDeltaValue(ZERO);
        row.setBillableOpening(ZERO);
        basis.setCostContractId(contract.getCostContractId());
        basis.setContractNo(contract.getContractNo());
        basis.setContractRevision(contract.getRevisionNo());
        basis.setFreeDays(contract.getFreeDays());
        basis.setRentStart(contract.getRentStart());
        basis.setRateName(rate.getRateName());
        basis.setRateNo(rate.getRateNo());
        basis.setRateVersion(rate.getVersion());
        basis.setLinkVersion(tariff.link().getVersion());
        basis.setCurrencyCode(contract.getCurrencyCode());
        basis.setFormulaCode(rate.getFormulaCode());
        basis.setUnitPrice(rate.getPrice());
        basis.setMinimumAmount(rate.getMinimumAmount());
        basis.setPeriodPricing(rate.getMinimumCycle() == MinimumCycleEnum.PERIOD || rate.getChargeScope() == ChargeScopeEnum.PERIOD);
        basis.setEvents(new ArrayList<>());
    }

    void register(RentStock stock, LocalDateTime receiveTime) {
        var origin = stock.getOrigin();
        var source = new RentSource();
        source.setStockOriginId(origin.getStockOriginId());
        source.setShipperId(origin.getShipperId());
        source.setSkuCode(origin.getSkuCode());
        source.setSkuCostType(origin.getSkuCostType());
        source.setBonded(origin.getBonded());
        source.setReceiveTime(receiveTime);
        source.setBillableFrom(receiveTime.toLocalDate().plusDays(basis.getFreeDays())
                .plusDays(basis.getRentStart() == RentStartEnum.NEXT ? 1 : 0));
        source.setSourceUnit(stock.unit(row.getCostBasis()));
        source.setConvertedClosing(ZERO);
        source.setOriginalClosing(ZERO);
        source.setClosingPallets(List.of());
        sources.put(source.getStockOriginId(), source);
        updateBalance(source, stock);
        source.setConvertedOpening(source.getConvertedClosing());
        source.setOriginalOpening(source.getOriginalClosing());
        source.setOpeningPallets(source.getClosingPallets());
        if (source.getBillableFrom().isBefore(row.getRentDate())) {
            if (row.getCostBasis() == CostBasisEnum.PALLET) {
                source.getOpeningPallets().forEach(key -> previousPallets.put(key, 1));
                row.setBillableOpening(BigDecimal.valueOf(previousPallets.size()));
            } else {
                row.setBillableOpening(row.getBillableOpening().add(source.getConvertedOpening()));
            }
        }
    }

    void open() {
        row.setOpeningValue(physical);
        row.setPeakValue(physical);
        row.setMaturedValue(billable.subtract(row.getBillableOpening()));
        row.setBillablePeak(billable);
        row.setOccupiedValue(billable);
    }

    private void updateBalance(RentSource source, RentStock stock) {
        var value = stock.amount(row.getCostBasis());
        var converted = stock.converted(row.getCostBasis(), row.getCostUnit(), value, measure);
        boolean charging = !source.getBillableFrom().isAfter(row.getRentDate());
        if (row.getCostBasis() == CostBasisEnum.PALLET) {
            var next = List.copyOf(stock.getPallets().keySet());
            physical = replacePallets(pallets, source.getClosingPallets(), next);
            if (charging) {
                billable = replacePallets(billablePallets, source.getClosingPallets(), next);
            }
            source.setClosingPallets(next);
        } else {
            var delta = converted.subtract(source.getConvertedClosing());
            physical = physical.add(delta);
            if (charging) {
                billable = billable.add(delta);
            }
        }
        source.setOriginalClosing(value);
        source.setConvertedClosing(converted);
    }

    private static BigDecimal replacePallets(Map<String, Integer> counts, List<String> previous, List<String> next) {
        for (String pallet : previous) {
            if (counts.merge(pallet, -1, Integer::sum) == 0) {
                counts.remove(pallet);
            }
        }
        next.forEach(pallet -> counts.merge(pallet, 1, Integer::sum));
        return BigDecimal.valueOf(counts.size());
    }

    void record(LocalDateTime businessTime, StockRentMovement line, RentStock balance) {
        var source = sources.get(line.getStockOriginId());
        if (source == null) {
            return;
        }
        if (event == null) {
            beforeEvent = billable;
            additions = ZERO;
            event = new RentEvent();
            event.setStockEventId(line.getStockEventId());
            event.setBizNo(line.getBizNo());
            event.setEventTime(line.getEventTime());
            event.setBusinessTime(businessTime);
            event.setMovements(new ArrayList<>());
        }
        var before = physical;
        var beforeBillable = billable;
        var original = source.getOriginalClosing();
        updateBalance(source, balance);
        var movement = new RentMovement();
        movement.setStockEventItemId(line.getStockEventItemId());
        movement.setStockOriginId(source.getStockOriginId());
        movement.setChangeType(line.getChangeType());
        movement.setPalletNo(line.getPalletNo());
        movement.setOriginalValue(source.getOriginalClosing().subtract(original));
        var delta = physical.subtract(before);
        movement.setConvertedValue(delta);
        event.getMovements().add(movement);
        additions = additions.add(billable.subtract(beforeBillable).max(ZERO));
        switch (line.getChangeType()) {
            case RECEIVE -> row.setInboundValue(row.getInboundValue().add(delta));
            case LOAD -> row.setOutboundValue(row.getOutboundValue().subtract(delta));
            case GAIN -> row.setGainValue(row.getGainValue().add(delta));
            case LOSS -> row.setLossValue(row.getLossValue().subtract(delta));
            default -> row.setPalletDeltaValue(row.getPalletDeltaValue().add(delta));
        }
    }

    void finishEvent() {
        if (event == null) {
            return;
        }
        event.setPhysical(physical);
        event.setBillable(billable);
        basis.getEvents().add(event);
        if (physical.compareTo(row.getPeakValue()) > 0) {
            row.setPeakValue(physical);
            row.setPeakEventId(event.getStockEventId());
        }
        row.setBillablePeak(row.getBillablePeak().max(billable));
        var increase = row.getCostBasis() == CostBasisEnum.PALLET ? billable.subtract(beforeEvent).max(ZERO) : additions;
        row.setOccupiedValue(row.getOccupiedValue().add(increase));
        event = null;
    }

    void close() {
        basis.setSources(List.copyOf(sources.values()));
        row.setClosingValue(physical);
        row.setBillableClosing(billable);
        row.setFreeValue(physical.subtract(billable));
        row.setCostValue(switch (row.getRentMethod()) {
            case CLOSING -> billable;
            case OCCUPIED -> row.getOccupiedValue();
            case PEAK -> row.getBillablePeak();
        });
    }

    void price(CostTariff tariff, BigDecimal value, int decimalPlaces) {
        var price = CostPriceEngine.price(tariff.rate(), tariff.ranges(), value, decimalPlaces);
        basis.setPricingValue(value);
        basis.setAmount(price.amount());
        basis.setRawAmount(price.rawAmount());
        basis.setMinimumAdded(price.minimumAdded());
        basis.setSteps(price.steps());
    }
}
