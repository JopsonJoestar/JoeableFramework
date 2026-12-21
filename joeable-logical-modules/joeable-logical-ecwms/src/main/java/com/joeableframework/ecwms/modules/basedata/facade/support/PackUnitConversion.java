package com.joeableframework.ecwms.modules.basedata.facade.support;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.PackLevelEnum;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackConvertParam;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** 四级包装的系数均相对主单位，层级之间不再连乘。 */
public final class PackUnitConversion {

    private PackUnitConversion() {
    }

    static String unit(Pack pack, PackLevelEnum level) {
        return switch (level) {
            case MAIN -> pack.getMainUnit();
            case INNER -> pack.getInnerUnit();
            case OUTER -> pack.getOuterUnit();
            case PALLET -> pack.getPalletUnit();
        };
    }

    static BigDecimal ratio(Pack pack, PackLevelEnum level) {
        return switch (level) {
            case MAIN -> BigDecimal.ONE;
            case INNER -> pack.getInnerQty();
            case OUTER -> pack.getOuterQty();
            case PALLET -> pack.getPalletQty();
        };
    }

    public static Set<String> validate(Pack pack) {
        Map<String, BigDecimal> ratios = new HashMap<>();
        for (PackLevelEnum level : PackLevelEnum.values()) {
            String unit = unit(pack, level);
            BigDecimal ratio = ratio(pack, level);
            if ((unit == null) != (ratio == null)) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, level.getLabel() + "的单位和数量必须成对填写");
            }
            if (unit != null) {
                BigDecimal previous = ratios.putIfAbsent(unit, ratio);
                if (previous != null && previous.compareTo(ratio) != 0) {
                    throw new BusinessException(ResultCode.BUSINESS_RULE_VIOLATION, "同一包装内相同单位的折合数量必须一致");
                }
            }
        }
        return ratios.keySet();
    }

    public static BigDecimal convert(Pack pack, PackConvertParam param) {
        BigDecimal quantity = BigDecimal.ZERO;
        for (PackLevelEnum level : PackLevelEnum.values()) {
            BigDecimal input = switch (level) {
                case MAIN -> param.getMainQty();
                case INNER -> param.getInnerQty();
                case OUTER -> param.getOuterQty();
                case PALLET -> param.getPalletQty();
            };
            if (input != null && input.signum() != 0) {
                BigDecimal ratio = ratio(pack, level);
                if (ratio == null) {
                    throw new BusinessException(ResultCode.INVALID_ARGUMENT, "未设置" + level.getLabel() + "换算关系");
                }
                quantity = quantity.add(input.multiply(ratio));
            }
        }
        return quantity;
    }
}
