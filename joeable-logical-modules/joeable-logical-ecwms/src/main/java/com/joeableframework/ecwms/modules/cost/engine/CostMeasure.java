package com.joeableframework.ecwms.modules.cost.engine;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.catalog.SkuCatalog;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuPackSnapshot;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.service.IUnitService;
import com.joeableframework.ecwms.modules.rule.engine.put.PutRuleEngine;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CostMeasure {

    private final IUnitService unitService;
    private final SkuCatalog skuCatalog;

    public BigDecimal convert(BigDecimal value, String source, String target, String packSnapshot) {
        if (value == null || source == null || target == null) {
            throw new BusinessException(ResultCode.BUSINESS_RULE_VIOLATION, "缺少计量值或计量单位");
        }
        if (source.equals(target)) {
            return value;
        }
        if (packSnapshot != null) {
            var pack = skuCatalog.readPack(packSnapshot);
            var from = factor(pack, source);
            var to = factor(pack, target);
            if (from != null && to != null && from.signum() > 0 && to.signum() > 0) {
                return value.multiply(from).divide(to, 18, RoundingMode.HALF_UP);
            }
        }
        var units = unitService.list(Wrappers.<Unit>lambdaQuery().in(Unit::getUnitCode, List.of(source, target)))
                .stream().collect(Collectors.toMap(Unit::getUnitCode, Function.identity()));
        var result = PutRuleEngine.convert(units, source, target, value, RoundingMode.HALF_UP);
        if (result == null) {
            throw new BusinessException(ResultCode.BUSINESS_RULE_VIOLATION, "缺少从 " + source + " 到 " + target + " 的换算关系");
        }
        return result;
    }

    private BigDecimal factor(SkuPackSnapshot pack, String code) {
        if (pack == null) {
            return null;
        }
        if (code.equals(pack.getMainUnit())) {
            return BigDecimal.ONE;
        }
        if (code.equals(pack.getInnerUnit())) {
            return pack.getInnerQty();
        }
        if (code.equals(pack.getOuterUnit())) {
            return pack.getOuterQty();
        }
        return code.equals(pack.getPalletUnit()) ? pack.getPalletQty() : null;
    }
}
