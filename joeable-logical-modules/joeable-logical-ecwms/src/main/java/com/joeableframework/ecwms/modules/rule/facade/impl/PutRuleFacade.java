package com.joeableframework.ecwms.modules.rule.facade.impl;

import com.joeableframework.ecwms.modules.rule.catalog.PutRuleCatalog;
import com.joeableframework.ecwms.modules.rule.convert.PutRuleConvert;
import com.joeableframework.ecwms.modules.rule.convert.PutRuleItemConvert;
import com.joeableframework.ecwms.modules.rule.domain.entity.PutRule;
import com.joeableframework.ecwms.modules.rule.domain.entity.PutRuleItem;
import com.joeableframework.ecwms.modules.rule.facade.IPutRuleFacade;
import com.joeableframework.ecwms.modules.rule.facade.support.AbstractRuleFacade;
import com.joeableframework.ecwms.modules.rule.facade.support.RuleCatalogLoader;
import com.joeableframework.ecwms.modules.rule.facade.support.RuleSimulator;
import com.joeableframework.ecwms.modules.rule.service.IPutRuleItemService;
import com.joeableframework.ecwms.modules.rule.service.IPutRuleService;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
public class PutRuleFacade extends AbstractRuleFacade<PutRule, PutRuleItem> implements IPutRuleFacade {

    public PutRuleFacade(IPutRuleService putRuleService, IPutRuleItemService putRuleItemService,
                         PutRuleConvert putRuleConvert, PutRuleItemConvert putRuleItemConvert,
                         PutRuleCatalog catalog, RuleCatalogLoader catalogLoader, RuleSimulator simulator, JsonMapper jsonMapper) {
        super(putRuleService, putRuleItemService, putRuleConvert, putRuleItemConvert,
                catalog, catalogLoader, simulator, jsonMapper);
    }
}
