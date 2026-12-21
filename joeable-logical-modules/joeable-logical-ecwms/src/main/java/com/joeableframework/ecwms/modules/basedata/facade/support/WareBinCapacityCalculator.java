package com.joeableframework.ecwms.modules.basedata.facade.support;

import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinCapacityQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.WareBinCapacityResult;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

/** 先沿各自的单位换算链锚定米、平方米、立方米，再跨维度计算。缺少唯一物理锚点时只允许手工填写。 */
public final class WareBinCapacityCalculator {

    private WareBinCapacityCalculator() {
    }

    public static WareBinCapacityResult calculate(WareBinCapacityQuery query, List<Unit> units) {
        var result = new WareBinCapacityResult();
        Unit length = select(units, UnitTypeEnum.L, query.getSizeUnit(), "m");
        Unit metre = select(units, UnitTypeEnum.L, null, "m");
        var rate = ratio(length, metre);
        if (rate == null) {
            return result;
        }
        BigDecimal area = query.getWareBinLength().multiply(query.getWareBinWidth()).multiply(rate.pow(2));
        Unit areaUnit = select(units, UnitTypeEnum.A, query.getAreaUnit(), "m²");
        BigDecimal areaRate = ratio(select(units, UnitTypeEnum.A, null, "m²"), areaUnit);
        if (areaRate != null) {
            result.setArea(area.multiply(areaRate).setScale(6, RoundingMode.HALF_UP));
            result.setAreaUnit(areaUnit.getUnitCode());
            result.setAreaLabel(areaUnit.getUnitSymbol() == null ? areaUnit.getUnitName() : areaUnit.getUnitSymbol());
        }
        Unit volumeUnit = select(units, UnitTypeEnum.V, query.getVolumeUnit(), "m³");
        BigDecimal volumeRate = ratio(select(units, UnitTypeEnum.V, null, "m³"), volumeUnit);
        if (query.getWareBinHeight() != null && volumeRate != null) {
            var volume = area.multiply(query.getWareBinHeight()).multiply(rate).multiply(volumeRate);
            result.setVolume(volume.setScale(6, RoundingMode.HALF_UP));
            result.setVolumeUnit(volumeUnit.getUnitCode());
            result.setVolumeLabel(volumeUnit.getUnitSymbol() == null ? volumeUnit.getUnitName() : volumeUnit.getUnitSymbol());
        }
        return result;
    }

    private static Unit select(List<Unit> units, UnitTypeEnum type, String code, String symbol) {
        var candidates = units.stream().filter(unit -> unit.getUnitType() == type)
                .filter(unit -> code == null ? symbol.equals(unit.getUnitSymbol()) : code.equals(unit.getUnitCode()))
                .toList();
        return candidates.size() == 1 ? candidates.getFirst() : null;
    }

    private static BigDecimal ratio(Unit source, Unit target) {
        if (source == null || target == null) {
            return null;
        }
        if (source.getUnitId().equals(target.getUnitId())) {
            return BigDecimal.ONE;
        }
        String sourceBase = Objects.requireNonNullElse(source.getBaseUnitId(), source.getUnitId());
        String targetBase = Objects.requireNonNullElse(target.getBaseUnitId(), target.getUnitId());
        if (!sourceBase.equals(targetBase) || source.getConversionRate() == null || target.getConversionRate() == null) {
            return null;
        }
        return source.getConversionRate().divide(target.getConversionRate(), MathContext.DECIMAL128);
    }
}
