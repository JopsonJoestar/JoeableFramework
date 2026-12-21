package com.joeableframework.ecwms.modules.pda.facade.support;

import cn.hutool.core.util.StrUtil;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaLimit;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaPosition;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.BinOccupancy;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class PdaPositionCapacityAssembler {

    private final StockCapacity stockCapacity;

    public void fill(String warehouseId, List<PdaPosition> positions) {
        if (positions.isEmpty()) {
            return;
        }
        var ids = positions.stream().map(PdaPosition::getWareBinId).collect(Collectors.toSet());
        var space = stockCapacity.load(warehouseId, ids, false);
        var rows = space.getContents().stream().collect(Collectors.groupingBy(BinOccupancy::getWareBinId));
        for (var position : positions) {
            var bin = space.getBins().get(position.getWareBinId());
            var contents = rows.getOrDefault(bin.getWareBinId(), List.of());
            var actual = pallets(contents, false);
            var planned = pallets(contents, true);
            planned.removeAll(actual);
            position.setLimits(List.of(
                    limit("QUANTITY", bin.getQtyUnit(), bin.getMaxQty(), contents, BinOccupancy::getQty),
                    limit("AREA", bin.getAreaUnit(), bin.getMaxArea(), contents, BinOccupancy::getArea),
                    limit("VOLUME", bin.getVolumeUnit(), bin.getMaxVolume(), contents, BinOccupancy::getVolume),
                    limit("GROSS", bin.getWeightUnit(), bin.getMaxWeight(), contents, BinOccupancy::getGross),
                    limit("PALLET", null, bin.getMaxPalletQty(), BigDecimal.valueOf(actual.size()), BigDecimal.valueOf(planned.size()))));
        }
    }

    private Set<String> pallets(List<BinOccupancy> contents, boolean planned) {
        return contents.stream().filter(row -> row.getPlanned() == planned).map(BinOccupancy::getPalletNo)
                .filter(StrUtil::isNotBlank).collect(Collectors.toSet());
    }

    private PdaLimit limit(String dimension, String unit, BigDecimal maximum, List<BinOccupancy> rows,
                           Function<BinOccupancy, BigDecimal> value) {
        return limit(dimension, unit, maximum, total(rows, false, value), total(rows, true, value));
    }

    private BigDecimal total(List<BinOccupancy> rows, boolean planned, Function<BinOccupancy, BigDecimal> value) {
        var total = BigDecimal.ZERO;
        for (var row : rows) {
            if (row.getPlanned() == planned) {
                var amount = value.apply(row);
                if (amount == null) {
                    return null;
                }
                total = total.add(amount);
            }
        }
        return total;
    }

    private PdaLimit limit(String dimension, String unit, BigDecimal maximum, BigDecimal actual, BigDecimal planned) {
        var result = new PdaLimit();
        result.setDimension(dimension);
        result.setUnit(unit);
        result.setMaximum(maximum);
        result.setActual(actual);
        result.setPlanned(planned);
        if (maximum != null && actual != null && planned != null) {
            result.setRemaining(maximum.subtract(actual).subtract(planned));
        }
        return result;
    }
}
