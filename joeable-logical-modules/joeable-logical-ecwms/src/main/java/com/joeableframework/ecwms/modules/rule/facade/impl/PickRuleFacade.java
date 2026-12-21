package com.joeableframework.ecwms.modules.rule.facade.impl;

import com.joeableframework.ecwms.modules.rule.catalog.PickRuleCatalog;
import com.joeableframework.ecwms.modules.rule.convert.PickRuleConvert;
import com.joeableframework.ecwms.modules.rule.convert.PickRuleItemConvert;
import com.joeableframework.ecwms.modules.rule.domain.entity.PickRule;
import com.joeableframework.ecwms.modules.rule.domain.entity.PickRuleItem;
import com.joeableframework.ecwms.modules.rule.facade.IPickRuleFacade;
import com.joeableframework.ecwms.modules.rule.service.IPickRuleItemService;
import com.joeableframework.ecwms.modules.rule.service.IPickRuleService;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
public class PickRuleFacade extends RuleFacade<PickRule, PickRuleItem> implements IPickRuleFacade {

    public PickRuleFacade(IPickRuleService pickRuleService, IPickRuleItemService pickRuleItemService,
                         PickRuleConvert pickRuleConvert, PickRuleItemConvert pickRuleItemConvert,
                         PickRuleCatalog catalog, RuleContext context, RuleSimulation simulation, JsonMapper jsonMapper) {
        super(pickRuleService, pickRuleItemService, pickRuleConvert, pickRuleItemConvert,
                catalog, context, simulation, jsonMapper);
    }
}
