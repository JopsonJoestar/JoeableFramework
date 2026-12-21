package com.joeableframework.ecwms.modules.cost.engine.rent;

import cn.hutool.core.util.StrUtil;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CostBasisEnum;
import com.joeableframework.ecwms.modules.cost.engine.CostMeasure;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRentMovement;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import static java.math.BigDecimal.ZERO;

/** 单个库存来源的重放余额。先按原计量累计，再换算当前余额，避免部分出库的逐行舍入尾差。 */
@RequiredArgsConstructor
final class RentStock {

    @Getter
    private final StockRentMovement origin;
    private final Map<CostBasisEnum, BigDecimal> values = new EnumMap<>(CostBasisEnum.class);
    private final EnumSet<CostBasisEnum> missing = EnumSet.noneOf(CostBasisEnum.class);
    // 同一来源跨日无收发时沿用折算余额，避免对同一单位逐日查库。
    private final Map<CostBasisEnum, Map<String, BigDecimal>> convertedBalances = new EnumMap<>(CostBasisEnum.class);
    @Getter
    private final Map<String, BigDecimal> pallets = new TreeMap<>();

    void apply(StockRentMovement movement, boolean trackPallets) {
        if (trackPallets) {
            String key = StrUtil.nullToEmpty(movement.getPalletNo());
            if (pallets.merge(key, movement.getDeltaQty(), BigDecimal::add).signum() == 0) {
                pallets.remove(key);
            }
        }
        switch (movement.getChangeType()) {
            case RECEIVE, LOAD, GAIN, LOSS -> {
                convertedBalances.clear();
                add(CostBasisEnum.QUANTITY, movement.getDeltaQty());
                add(CostBasisEnum.PIECE, movement.getDeltaPiece());
                add(CostBasisEnum.NET, movement.getDeltaNetWeight());
                add(CostBasisEnum.GROSS, movement.getDeltaGrossWeight());
                add(CostBasisEnum.VOLUME, movement.getDeltaVolume());
            }
            default -> {
                // 成对内部移动只改变实物托盘的组成。
            }
        }
    }

    private void add(CostBasisEnum basis, BigDecimal delta) {
        if (delta == null) {
            missing.add(basis);
        } else {
            values.merge(basis, delta, BigDecimal::add);
        }
    }

    boolean depleted() {
        return values.getOrDefault(CostBasisEnum.QUANTITY, ZERO).signum() == 0 && pallets.isEmpty();
    }

    String unit(CostBasisEnum basis) {
        return switch (basis) {
            case QUANTITY -> origin.getQtyUnit();
            case PIECE -> origin.getPieceUnit();
            case NET, GROSS -> origin.getWeightUnit();
            case VOLUME -> origin.getVolumeUnit();
            case PALLET -> null;
            default -> throw new BusinessException(ResultCode.INVALID_ARGUMENT, "仓租不支持" + basis.getLabel() + "计费");
        };
    }

    BigDecimal amount(CostBasisEnum basis) {
        if (basis == CostBasisEnum.PALLET) {
            if (pallets.keySet().stream().anyMatch(StrUtil::isBlank)
                    || pallets.values().stream().anyMatch(value -> value.signum() < 0)) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "库存来源 " + origin.getStockOriginId() + " 无法核实实物托盘");
            }
            return BigDecimal.valueOf(pallets.size());
        }
        if (missing.contains(basis) || StrUtil.isBlank(unit(basis))) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE,
                    "库存来源 " + origin.getStockOriginId() + " 缺少" + basis.getLabel() + "或计量单位");
        }
        BigDecimal value = values.getOrDefault(basis, ZERO);
        if (value.signum() < 0 || values.getOrDefault(CostBasisEnum.QUANTITY, ZERO).signum() < 0) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE,
                    "库存来源 " + origin.getStockOriginId() + " 出现负结存，请核对收货和实际装车时间");
        }
        return value;
    }

    BigDecimal converted(CostBasisEnum basis, String target, BigDecimal value, CostMeasure measure) {
        if (basis == CostBasisEnum.PALLET || value.signum() == 0) {
            return value;
        }
        return convertedBalances.computeIfAbsent(basis, key -> new HashMap<>()).computeIfAbsent(target, key -> {
            try {
                return measure.convert(value, unit(basis), target, origin.getPackSnapshot()).setScale(6, RoundingMode.HALF_UP);
            } catch (BusinessException ex) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "库存来源 " + origin.getStockOriginId() + " " + ex.getMessage());
            }
        });
    }
}
