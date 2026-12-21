package com.joeableframework.ecwms.modules.rule.catalog;

import com.joeableframework.ecwms.common.enums.RuleCodeEnum;
import com.joeableframework.ecwms.common.enums.WareZoneModeEnum;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleDefinition;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleField;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PutRuleCatalog extends RuleCatalog {

    private static final List<RuleDefinition> STEPS = List.of(
            step(RuleCodeEnum.ZONE, "限定或优先一个或多个库区", RulePhase.FILTER,
                    zoneMode(), zones()),
            step(RuleCodeEnum.FUNCTION, "只保留选定用途的库区", RulePhase.FILTER,
                    functions()),
            step(RuleCodeEnum.MODE, "限定普通或保税区域", RulePhase.FILTER,
                    multiple("modes", WareZoneModeEnum.values())),
            step(RuleCodeEnum.BIN, "限定货架、托盘位等库位类型", RulePhase.FILTER,
                    bins()),
            step(RuleCodeEnum.EMPTY, "排除已有实物或待执行计划的库位", RulePhase.FILTER),
            step(RuleCodeEnum.MIXING, "逐条核对库存和待上架记录的属性", RulePhase.FILTER,
                    new RuleField("attributes", "MULTIPLE", List.of("ENTRUSTER", "SHIPPER", "PRODUCT", "BATCH", "PACK", "PRODUCTION", "SUPPLIER"), List.of("SHIPPER"), true)),
            step(RuleCodeEnum.PRODUCT, "优先已经存放该商品的库位", RulePhase.PREFER),
            step(RuleCodeEnum.BATCH, "优先同商品且同批号的库位", RulePhase.PREFER),
            step(RuleCodeEnum.PACK, "优先已有相同包装的库位", RulePhase.PREFER),
            step(RuleCodeEnum.PRODUCTION, "优先相同生产日期", RulePhase.PREFER),
            step(RuleCodeEnum.VACANT, "优先没有实物和待上架计划的库位", RulePhase.PREFER),
            step(RuleCodeEnum.CAPACITY, "按指定维度换算后比较剩余容量", RulePhase.SORT,
                    choice("dimension", "QUANTITY", "AREA", "VOLUME", "GROSS", "PALLET"), direction()),
            step(RuleCodeEnum.SEQUENCE, "按库位档案的作业次序排列", RulePhase.SORT,
                    direction()));

    @Override
    public RuleKind kind() {
        return RuleKind.PUT;
    }

    @Override
    public List<RuleDefinition> definitions() {
        return STEPS;
    }
}
