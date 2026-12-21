package com.joeableframework.ecwms.modules.rule.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RulePageQuery;
import com.joeableframework.ecwms.modules.rule.domain.entity.WaveRule;
import com.joeableframework.ecwms.modules.rule.mapper.WaveRuleMapper;
import com.joeableframework.ecwms.modules.rule.service.IWaveRuleService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WaveRuleService extends CrudService<WaveRuleMapper, WaveRule> implements IWaveRuleService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<WaveRule> listPage(RulePageQuery query) {
        return listPage(query, Wrappers.<WaveRule>lambdaQuery()
                .eq(query.getWarehouseId() != null, WaveRule::getWarehouseId, query.getWarehouseId())
                .eq(query.getEntrusterId() != null, WaveRule::getEntrusterId, query.getEntrusterId())
                .eq(query.getCarrierId() != null, WaveRule::getCarrierId, query.getCarrierId())
                .eq(query.getEnabled() != null, WaveRule::getEnabled, query.getEnabled())
                .like(StrUtil.isNotBlank(query.getKeyword()), WaveRule::getRuleName, query.getKeyword())
                .orderByAsc(WaveRule::getRulePriority, WaveRule::getRuleName, WaveRule::getRuleId));
    }

    @Override
    public List<WaveRule> listEnabled(String warehouseId) {
        return list(Wrappers.<WaveRule>lambdaQuery()
                .eq(WaveRule::getWarehouseId, warehouseId).eq(WaveRule::getEnabled, true)
                .orderByAsc(WaveRule::getRulePriority, WaveRule::getRuleId));
    }

    @Override
    public boolean updateEnabledById(WaveRule entity, Boolean enabled) {
        return updateFieldsById(entity, fields -> fields.set(WaveRule::getEnabled, enabled));
    }

    @Override
    public boolean deleteByIdAndVersion(WaveRule entity) {
        return delete(Wrappers.<WaveRule>lambdaQuery().eq(WaveRule::getRuleId, entity.getRuleId())
                .eq(WaveRule::getVersion, entity.getVersion()));
    }
}
