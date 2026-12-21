package com.joeableframework.ecwms.modules.rule.facade.impl;

import com.joeableframework.ecwms.modules.rule.catalog.PutRuleCatalog;
import com.joeableframework.ecwms.modules.rule.convert.PutRuleConvert;
import com.joeableframework.ecwms.modules.rule.convert.PutRuleItemConvert;
import com.joeableframework.ecwms.modules.rule.domain.entity.PutRule;
import com.joeableframework.ecwms.modules.rule.domain.entity.PutRuleItem;
import com.joeableframework.ecwms.modules.rule.facade.IPutRuleFacade;
import com.joeableframework.ecwms.modules.rule.service.IPutRuleItemService;
import com.joeableframework.ecwms.modules.rule.service.IPutRuleService;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
public class PutRuleFacade extends RuleFacade<PutRule, PutRuleItem> implements IPutRuleFacade {

    public PutRuleFacade(IPutRuleService putRuleService, IPutRuleItemService putRuleItemService,
                         PutRuleConvert putRuleConvert, PutRuleItemConvert putRuleItemConvert,
                         PutRuleCatalog catalog, RuleContext context, RuleSimulation simulation, JsonMapper jsonMapper) {
        super(putRuleService, putRuleItemService, putRuleConvert, putRuleItemConvert,
                catalog, context, simulation, jsonMapper);
    }
}
