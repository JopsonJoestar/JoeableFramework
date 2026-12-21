package com.joeableframework.ecwms.modules.rule.facade.impl;

import com.joeableframework.ecwms.modules.rule.catalog.WaveRuleCatalog;
import com.joeableframework.ecwms.modules.rule.convert.WaveRuleConvert;
import com.joeableframework.ecwms.modules.rule.convert.WaveRuleItemConvert;
import com.joeableframework.ecwms.modules.rule.domain.entity.WaveRule;
import com.joeableframework.ecwms.modules.rule.domain.entity.WaveRuleItem;
import com.joeableframework.ecwms.modules.rule.facade.IWaveRuleFacade;
import com.joeableframework.ecwms.modules.rule.facade.support.AbstractRuleFacade;
import com.joeableframework.ecwms.modules.rule.facade.support.RuleCatalogLoader;
import com.joeableframework.ecwms.modules.rule.facade.support.RuleSimulator;
import com.joeableframework.ecwms.modules.rule.service.IWaveRuleItemService;
import com.joeableframework.ecwms.modules.rule.service.IWaveRuleService;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
public class WaveRuleFacade extends AbstractRuleFacade<WaveRule, WaveRuleItem> implements IWaveRuleFacade {

    public WaveRuleFacade(IWaveRuleService waveRuleService, IWaveRuleItemService waveRuleItemService,
                         WaveRuleConvert waveRuleConvert, WaveRuleItemConvert waveRuleItemConvert,
                         WaveRuleCatalog catalog, RuleCatalogLoader catalogLoader, RuleSimulator simulator, JsonMapper jsonMapper) {
        super(waveRuleService, waveRuleItemService, waveRuleConvert, waveRuleItemConvert,
                catalog, catalogLoader, simulator, jsonMapper);
    }
}
