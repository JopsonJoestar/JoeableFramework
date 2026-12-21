package com.joeableframework.ecwms.modules.rule.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.modules.rule.domain.entity.WaveRuleItem;
import com.joeableframework.ecwms.modules.rule.mapper.WaveRuleItemMapper;
import com.joeableframework.ecwms.modules.rule.service.IWaveRuleItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WaveRuleItemService extends CrudService<WaveRuleItemMapper, WaveRuleItem> implements IWaveRuleItemService {

    @Override
    public List<WaveRuleItem> listByRuleId(String ruleId) {
        return list(Wrappers.<WaveRuleItem>lambdaQuery().eq(WaveRuleItem::getRuleId, ruleId)
                .orderByAsc(WaveRuleItem::getRuleOrder));
    }

    @Override
    public void deleteByRuleId(String ruleId) {
        delete(Wrappers.<WaveRuleItem>lambdaQuery().eq(WaveRuleItem::getRuleId, ruleId));
    }
}
