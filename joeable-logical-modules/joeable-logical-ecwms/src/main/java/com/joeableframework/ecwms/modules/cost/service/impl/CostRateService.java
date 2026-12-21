package com.joeableframework.ecwms.modules.cost.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRatePageQuery;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRate;
import com.joeableframework.ecwms.modules.cost.mapper.CostRateMapper;
import com.joeableframework.ecwms.modules.cost.service.ICostRateService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class CostRateService extends CrudService<CostRateMapper, CostRate>
        implements ICostRateService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<CostRate> listPage(CostRatePageQuery query, boolean options) {
        var filter = Wrappers.<CostRate>lambdaQuery()
                .eq(query.getWarehouseId() != null, CostRate::getWarehouseId, query.getWarehouseId())
                .eq(query.getCurrencyCode() != null, CostRate::getCurrencyCode, query.getCurrencyCode())
                .eq(query.getIeTag() != null, CostRate::getIeTag, query.getIeTag())
                .eq(query.getCostRateCode() != null, CostRate::getCostRateCode, query.getCostRateCode())
                .and(StrUtil.isNotBlank(query.getKeyword()), match -> match
                        .apply("LOCATE({0}, rate_no) > 0", query.getKeyword())
                        .or().apply("LOCATE({0}, rate_name) > 0", query.getKeyword()))
                .orderByDesc(CostRate::getCreateTime, CostRate::getCostRateId);
        if (options) {
            return listPage(query, filter.select(CostRate::getCostRateId, CostRate::getRateNo, CostRate::getRateName,
                            CostRate::getCostRateCode, CostRate::getCostBasis, CostRate::getEffectiveStartTime,
                            CostRate::getEffectiveEndTime)
                    .eq(CostRate::getEnabled, true).isNotNull(CostRate::getAuditTime));
        }
        return listPage(query, filter
                .eq(query.getEnabled() != null, CostRate::getEnabled, query.getEnabled())
                .isNotNull(Boolean.TRUE.equals(query.getAudited()), CostRate::getAuditTime)
                .isNull(Boolean.FALSE.equals(query.getAudited()), CostRate::getAuditTime));
    }

    @Override
    public boolean existsByRateNo(String rateNo) {
        return getBaseMapper().existsByRateNo(rateNo);
    }

    @Override
    public CostRate lock(String costRateId) {
        return getOneOpt(Wrappers.<CostRate>lambdaQuery()
                .eq(CostRate::getCostRateId, costRateId).last("FOR UPDATE"))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
    }

    @Override
    public boolean updateAuditById(CostRate entity, String auditId, LocalDateTime auditTime) {
        return updateFieldsById(entity, fields -> fields
                .set(CostRate::getAuditId, auditId).set(CostRate::getAuditTime, auditTime));
    }

    @Override
    public boolean updateEnabledById(CostRate entity, Boolean enabled) {
        return updateFieldsById(entity, fields -> fields.set(CostRate::getEnabled, enabled));
    }
}
