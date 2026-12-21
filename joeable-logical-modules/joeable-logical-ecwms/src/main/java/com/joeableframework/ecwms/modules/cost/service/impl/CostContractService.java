package com.joeableframework.ecwms.modules.cost.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractPageQuery;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;
import com.joeableframework.ecwms.modules.cost.mapper.CostContractMapper;
import com.joeableframework.ecwms.modules.cost.service.ICostContractService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CostContractService extends CrudService<CostContractMapper, CostContract>
        implements ICostContractService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<CostContract> listPage(CostContractPageQuery query) {
        var filter = Wrappers.<CostContract>lambdaQuery()
                .eq(query.getWarehouseId() != null, CostContract::getWarehouseId, query.getWarehouseId())
                .eq(query.getCurrencyCode() != null, CostContract::getCurrencyCode, query.getCurrencyCode())
                .eq(query.getIeTag() != null, CostContract::getIeTag, query.getIeTag())
                .eq(query.getEntrusterId() != null, CostContract::getEntrusterId, query.getEntrusterId())
                .eq(query.getCostCustomerId() != null, CostContract::getCostCustomerId, query.getCostCustomerId())
                .and(StrUtil.isNotBlank(query.getKeyword()), match -> match
                        .apply("LOCATE({0}, contract_no) > 0", query.getKeyword())
                        .or().apply("LOCATE({0}, contract_name) > 0", query.getKeyword()))
                .orderByDesc(CostContract::getCreateTime, CostContract::getCostContractId);
        return listPage(query, filter
                .eq(query.getEnabled() != null, CostContract::getEnabled, query.getEnabled())
                .isNotNull(Boolean.TRUE.equals(query.getAudited()), CostContract::getAuditTime)
                .isNull(Boolean.FALSE.equals(query.getAudited()), CostContract::getAuditTime));
    }

    @Override
    public Integer getLastRevision(String contractNo) {
        return getBaseMapper().getLastRevision(contractNo);
    }

    @Override
    public CostContract lock(String costContractId) {
        return getOneOpt(Wrappers.<CostContract>lambdaQuery()
                .eq(CostContract::getCostContractId, costContractId).last("FOR UPDATE"))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
    }

    @Override
    public CostContract getPreviousForUpdate(String contractNo, Integer revisionNo) {
        return list(Wrappers.<CostContract>lambdaQuery()
                .select(CostContract::getCostContractId, CostContract::getRevisionNo, CostContract::getSysOrgCode,
                        CostContract::getCreateId, CostContract::getVersion,
                        CostContract::getEffectiveStartTime, CostContract::getEffectiveEndTime)
                .eq(CostContract::getContractNo, contractNo).lt(CostContract::getRevisionNo, revisionNo)
                .orderByDesc(CostContract::getRevisionNo).last("LIMIT 1 FOR UPDATE")).stream().findFirst()
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "未找到前一版本"));
    }

    @Override
    public boolean updateAuditById(CostContract entity, String auditId, LocalDateTime auditTime) {
        return updateFieldsById(entity, fields -> fields
                .set(CostContract::getAuditId, auditId).set(CostContract::getAuditTime, auditTime));
    }

    @Override
    public boolean updateEnabledById(CostContract entity, Boolean enabled) {
        return updateFieldsById(entity, fields -> fields.set(CostContract::getEnabled, enabled));
    }

    @Override
    public boolean updateEndById(CostContract contract, LocalDateTime end) {
        return updateFieldsById(contract, fields -> fields.set(CostContract::getEffectiveEndTime, end));
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public List<CostContract> listOptions(String warehouseId) {
        return list(optionFields()
                .eq(CostContract::getWarehouseId, warehouseId).eq(CostContract::getEnabled, true)
                .isNotNull(CostContract::getAuditTime)
                .orderByAsc(CostContract::getContractNo).orderByDesc(CostContract::getRevisionNo));
    }

    private LambdaQueryWrapper<CostContract> optionFields() {
        return Wrappers.<CostContract>lambdaQuery()
                .select(CostContract::getCostContractId, CostContract::getContractNo, CostContract::getContractName,
                        CostContract::getWarehouseId, CostContract::getRevisionNo, CostContract::getEntrusterId,
                        CostContract::getCostCustomerId, CostContract::getCurrencyCode, CostContract::getIeTag,
                        CostContract::getEffectiveStartTime, CostContract::getEffectiveEndTime);
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public List<CostContract> listRevisions(String contractNo) {
        return list(optionFields().eq(CostContract::getContractNo, contractNo)
                .orderByDesc(CostContract::getRevisionNo));
    }
}
