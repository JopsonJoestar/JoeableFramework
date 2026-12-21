package com.joeableframework.ecwms.modules.rule.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RulePageQuery;
import com.joeableframework.ecwms.modules.rule.domain.entity.PickRule;
import com.joeableframework.ecwms.modules.rule.mapper.PickRuleMapper;
import com.joeableframework.ecwms.modules.rule.service.IPickRuleService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PickRuleService extends CrudService<PickRuleMapper, PickRule> implements IPickRuleService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<PickRule> listPage(RulePageQuery query) {
        return listPage(query, Wrappers.<PickRule>lambdaQuery()
                .eq(query.getWarehouseId() != null, PickRule::getWarehouseId, query.getWarehouseId())
                .eq(query.getEntrusterId() != null, PickRule::getEntrusterId, query.getEntrusterId())
                .eq(query.getSkuId() != null, PickRule::getSkuId, query.getSkuId())
                .eq(query.getEnabled() != null, PickRule::getEnabled, query.getEnabled())
                .like(StrUtil.isNotBlank(query.getKeyword()), PickRule::getRuleName, query.getKeyword())
                .orderByAsc(PickRule::getRulePriority, PickRule::getRuleName, PickRule::getRuleId));
    }

    @Override
    public List<PickRule> listEnabled(String warehouseId) {
        return list(Wrappers.<PickRule>lambdaQuery()
                .eq(PickRule::getWarehouseId, warehouseId).eq(PickRule::getEnabled, true)
                .orderByAsc(PickRule::getRulePriority, PickRule::getRuleId));
    }

    @Override
    public boolean updateEnabledById(PickRule entity, Boolean enabled) {
        return updateFieldsById(entity, fields -> fields.set(PickRule::getEnabled, enabled));
    }

    @Override
    public boolean deleteByIdAndVersion(PickRule entity) {
        return delete(Wrappers.<PickRule>lambdaQuery().eq(PickRule::getRuleId, entity.getRuleId())
                .eq(PickRule::getVersion, entity.getVersion()));
    }
}
