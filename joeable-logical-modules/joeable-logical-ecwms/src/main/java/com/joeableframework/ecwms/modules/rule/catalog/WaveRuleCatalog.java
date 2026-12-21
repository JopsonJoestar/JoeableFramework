package com.joeableframework.ecwms.modules.rule.catalog;

import com.joeableframework.ecwms.common.enums.LocoutTypeEnum;
import com.joeableframework.ecwms.common.enums.RuleCodeEnum;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleDefinition;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleField;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class WaveRuleCatalog extends RuleCatalog {

    private static final List<RuleDefinition> STEPS = List.of(
            step(RuleCodeEnum.WINDOW, "按仓库当地时间筛选创建时间，含起点不含终点", RulePhase.FILTER,
                    new RuleField("start", "CLOCK", List.of(), "08:00", true),
                    new RuleField("end", "CLOCK", List.of(), "18:00", true)),
            step(RuleCodeEnum.PLATFORM, "按平台筛选或分组", RulePhase.GROUP,
                    new RuleField("values", "TAGS", List.of(), List.of(), false),
                    new RuleField("group", "SWITCH", List.of(), true, true)),
            step(RuleCodeEnum.TYPE, "按订单类型筛选或分组", RulePhase.GROUP,
                    new RuleField("values", "MULTIPLE", codes(LocoutTypeEnum.values()), List.of(), false),
                    new RuleField("group", "SWITCH", List.of(), true, true)),
            step(RuleCodeEnum.EXPRESS, "按快递公司筛选或分组", RulePhase.GROUP,
                    new RuleField("values", "TAGS", List.of(), List.of(), false),
                    new RuleField("group", "SWITCH", List.of(), true, true)),
            step(RuleCodeEnum.CONSIGNEE, "按收货方进一步分组", RulePhase.GROUP),
            step(RuleCodeEnum.VEHICLE, "按车牌进一步分组", RulePhase.GROUP),
            step(RuleCodeEnum.CREATED, "按创建时间排序", RulePhase.SORT,
                    direction()),
            step(RuleCodeEnum.SENDING, "按预计发货时间排序", RulePhase.SORT,
                    direction()),
            step(RuleCodeEnum.DELIVERY, "按要求交货时间排序", RulePhase.SORT,
                    direction()));

    @Override
    public RuleKind kind() {
        return RuleKind.WAVE;
    }

    @Override
    public List<RuleDefinition> definitions() {
        return STEPS;
    }
}
