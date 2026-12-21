package com.joeableframework.ecwms.modules.rule.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.modules.rule.domain.entity.PutRuleItem;
import com.joeableframework.ecwms.modules.rule.mapper.PutRuleItemMapper;
import com.joeableframework.ecwms.modules.rule.service.IPutRuleItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PutRuleItemService extends CrudService<PutRuleItemMapper, PutRuleItem> implements IPutRuleItemService {

    @Override
    public List<PutRuleItem> listByRuleId(String ruleId) {
        return list(Wrappers.<PutRuleItem>lambdaQuery().eq(PutRuleItem::getRuleId, ruleId)
                .orderByAsc(PutRuleItem::getRuleOrder));
    }

    @Override
    public void deleteByRuleId(String ruleId) {
        delete(Wrappers.<PutRuleItem>lambdaQuery().eq(PutRuleItem::getRuleId, ruleId));
    }
}
