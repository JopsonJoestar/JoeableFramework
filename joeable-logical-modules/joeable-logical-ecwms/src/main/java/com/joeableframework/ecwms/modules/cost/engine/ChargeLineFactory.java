package com.joeableframework.ecwms.modules.cost.engine;

import com.joeableframework.ecwms.common.enums.CostGenerationEnum;
import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContractRate;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostItem;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostItemRate;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRentDay;
import com.joeableframework.ecwms.modules.cost.engine.pricing.CostPriceEngine;
import com.joeableframework.ecwms.modules.stock.service.StockLedger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
@RequiredArgsConstructor
class ChargeLineFactory {

    private final JsonMapper json;
    private final StockLedger ledger;

    CostLine price(CostContext context, CostPeriod period, CostTariff tariff, CostNodeEnum node,
                   String object, BigDecimal value, Object facts, List<CostRentDay> days) {
        var rate = tariff.rate();
        var contract = context.contract();
        int precision = context.currency().getDecimalPlaces();
        var quantity = value.setScale(6, RoundingMode.HALF_UP);
        var price = CostPriceEngine.price(rate, tariff.ranges(), quantity, precision);
        var item = new CostItem();
        item.setCostContractRateId(tariff.link().getCostContractRateId());
        item.setGenerationType(CostGenerationEnum.AUTOMATIC);
        item.setBusinessNode(node);
        item.setChargeScope(rate.getChargeScope());
        item.setBillingObject(object);
        item.setCostRateCode(rate.getCostRateCode());
        item.setBillingKey(ledger.hash(List.of(contract.getCostContractId(), tariff.link().getCostContractRateId(),
                rate.getCostRateCode(), contract.getCostCustomerId(), contract.getIeTag(), node, rate.getChargeScope(), object, period)));
        item.setCostStartTime(period.start().atStartOfDay());
        item.setCostEndTime(period.end().atStartOfDay());
        item.setIeTag(contract.getIeTag());
        item.setCurrencyCode(contract.getCurrencyCode());
        item.setDecimalPlaces(precision);
        item.setCostBasis(rate.getCostBasis());
        item.setCostUnit(rate.getCostUnit());
        item.setCostValue(quantity);
        item.setPrice(rate.getPrice());
        item.setAmount(price.amount());
        item.setSourceJson(json.writeValueAsString(facts));
        var snapshot = new CostItemRate();
        snapshot.setCostRateId(rate.getCostRateId());
        snapshot.setContractSnapshot(json.writeValueAsString(new Terms(contract, tariff.link())));
        snapshot.setCostRateJson(json.writeValueAsString(rate));
        snapshot.setCostRateRangeJson(json.writeValueAsString(tariff.ranges()));
        snapshot.setItemRateRangeJson(json.writeValueAsString(price.steps()));
        snapshot.setCalculationJson(json.writeValueAsString(price));
        return new CostLine(item, snapshot, days);
    }

    private record Terms(CostContract contract,
                         CostContractRate link) {
    }
}
