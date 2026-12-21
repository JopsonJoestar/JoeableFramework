package com.joeableframework.ecwms.modules.rule.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.modules.rule.domain.entity.PickRuleItem;
import com.joeableframework.ecwms.modules.rule.mapper.PickRuleItemMapper;
import com.joeableframework.ecwms.modules.rule.service.IPickRuleItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PickRuleItemService extends CrudService<PickRuleItemMapper, PickRuleItem> implements IPickRuleItemService {

    @Override
    public List<PickRuleItem> listByRuleId(String ruleId) {
        return list(Wrappers.<PickRuleItem>lambdaQuery().eq(PickRuleItem::getRuleId, ruleId)
                .orderByAsc(PickRuleItem::getRuleOrder));
    }

    @Override
    public void deleteByRuleId(String ruleId) {
        delete(Wrappers.<PickRuleItem>lambdaQuery().eq(PickRuleItem::getRuleId, ruleId));
    }
}
