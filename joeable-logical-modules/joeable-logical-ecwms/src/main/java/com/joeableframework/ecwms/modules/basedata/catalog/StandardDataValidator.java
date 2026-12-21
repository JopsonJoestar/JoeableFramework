package com.joeableframework.ecwms.modules.basedata.catalog;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Country;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Currency;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.service.ICountryService;
import com.joeableframework.ecwms.modules.basedata.service.ICurrencyService;
import com.joeableframework.ecwms.modules.basedata.service.IUnitService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StandardDataValidator {

    private final ICountryService countryService;
    private final ICurrencyService currencyService;
    private final IUnitService unitService;

    public void requireCountry(String code) {
        if (code != null && !countryService.exists(Wrappers.<Country>lambdaQuery()
                .eq(Country::getCountryCode, code).eq(Country::getEnabled, true))) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择有效的国别");
        }
    }

    public void requireCurrency(String code) {
        if (code != null && !currencyService.exists(Wrappers.<Currency>lambdaQuery()
                .eq(Currency::getCurrencyCode, code).eq(Currency::getEnabled, true))) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择有效的币别");
        }
    }

    public Unit unit(String code) {
        return unitService.getOneOpt(Wrappers.<Unit>lambdaQuery().eq(Unit::getUnitCode, code)
                .eq(Unit::getEnabled, true)).orElseThrow(
                () -> new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择有效的计量单位"));
    }

    public void requireUnit(String code, UnitTypeEnum type) {
        if (code != null) {
            var unit = unit(code);
            if (type != null && type != unit.getUnitType()) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "计量单位类型应为" + type.getLabel());
            }
        }
    }
}
