package com.joeableframework.ecwms.modules.rule.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RulePageQuery;
import com.joeableframework.ecwms.modules.rule.domain.entity.PutRule;
import com.joeableframework.ecwms.modules.rule.mapper.PutRuleMapper;
import com.joeableframework.ecwms.modules.rule.service.IPutRuleService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PutRuleService extends CrudService<PutRuleMapper, PutRule> implements IPutRuleService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<PutRule> listPage(RulePageQuery query) {
        return listPage(query, Wrappers.<PutRule>lambdaQuery()
                .eq(query.getWarehouseId() != null, PutRule::getWarehouseId, query.getWarehouseId())
                .eq(query.getEntrusterId() != null, PutRule::getEntrusterId, query.getEntrusterId())
                .eq(query.getSkuId() != null, PutRule::getSkuId, query.getSkuId())
                .eq(query.getEnabled() != null, PutRule::getEnabled, query.getEnabled())
                .like(StrUtil.isNotBlank(query.getKeyword()), PutRule::getRuleName, query.getKeyword())
                .orderByAsc(PutRule::getRulePriority, PutRule::getRuleName, PutRule::getRuleId));
    }

    @Override
    public List<PutRule> listEnabled(String warehouseId) {
        return list(Wrappers.<PutRule>lambdaQuery()
                .eq(PutRule::getWarehouseId, warehouseId).eq(PutRule::getEnabled, true)
                .orderByAsc(PutRule::getRulePriority, PutRule::getRuleId));
    }

    @Override
    public boolean updateEnabledById(PutRule entity, Boolean enabled) {
        return updateFieldsById(entity, fields -> fields.set(PutRule::getEnabled, enabled));
    }

    @Override
    public boolean deleteByIdAndVersion(PutRule entity) {
        return delete(Wrappers.<PutRule>lambdaQuery().eq(PutRule::getRuleId, entity.getRuleId())
                .eq(PutRule::getVersion, entity.getVersion()));
    }
}
