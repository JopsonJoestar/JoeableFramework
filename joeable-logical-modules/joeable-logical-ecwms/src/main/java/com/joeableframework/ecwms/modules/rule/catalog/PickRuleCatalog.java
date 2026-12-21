package com.joeableframework.ecwms.modules.rule.catalog;

import com.joeableframework.ecwms.common.enums.RuleCodeEnum;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleDefinition;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PickRuleCatalog extends RuleCatalog {

    private static final List<RuleDefinition> STEPS = List.of(
            step(RuleCodeEnum.ZONE, "限定或优先一个或多个库区", RulePhase.FILTER,
                    zoneMode(), zones()),
            step(RuleCodeEnum.FUNCTION, "只保留选定用途的库区", RulePhase.FILTER,
                    functions()),
            step(RuleCodeEnum.BIN, "限定货架、托盘位等库位类型", RulePhase.FILTER,
                    bins()),
            step(RuleCodeEnum.RECEIPT, "升序为先进先出，降序为后进先出", RulePhase.SORT,
                    direction()),
            step(RuleCodeEnum.EXPIRY, "按到期日期升序，单独处理缺失日期", RulePhase.SORT,
                    choice("missingExpiryPolicy", "REJECT", "LAST")),
            step(RuleCodeEnum.PRODUCTION, "按库存来源生产日期排序", RulePhase.SORT,
                    direction()),
            step(RuleCodeEnum.PALLET, "按实际可用整托数和托盘倍率计算", RulePhase.PREFER),
            step(RuleCodeEnum.CARTON, "按实际可用整箱数和箱规计算", RulePhase.PREFER),
            step(RuleCodeEnum.LOOSE, "优先消耗整托、整箱之外的余量", RulePhase.PREFER),
            step(RuleCodeEnum.EXACT, "按所选维度与剩余需求比较", RulePhase.PREFER,
                    choice("measureDimension", "QUANTITY", "PIECE", "VOLUME", "NET", "GROSS")),
            step(RuleCodeEnum.CONCENTRATE, "优先可满足剩余数量的库位", RulePhase.PREFER),
            step(RuleCodeEnum.SEQUENCE, "按库位档案的作业次序排列", RulePhase.SORT,
                    direction()));

    @Override
    public RuleKind kind() {
        return RuleKind.PICK;
    }

    @Override
    public List<RuleDefinition> definitions() {
        return STEPS;
    }
}
