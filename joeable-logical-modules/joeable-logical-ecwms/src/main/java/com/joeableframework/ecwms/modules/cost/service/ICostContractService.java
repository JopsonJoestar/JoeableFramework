package com.joeableframework.ecwms.modules.cost.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractPageQuery;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.time.LocalDateTime;
import java.util.List;

public interface ICostContractService extends ICrudService<CostContract> {

    PageResult<CostContract> listPage(CostContractPageQuery query);

    Integer getLastRevision(String contractNo);

    CostContract lock(String costContractId);

    CostContract getPreviousForUpdate(String contractNo, Integer revisionNo);

    boolean updateAuditById(CostContract entity, String auditId, LocalDateTime auditTime);

    boolean updateEnabledById(CostContract entity, Boolean enabled);

    boolean updateEndById(CostContract contract, LocalDateTime end);

    List<CostContract> listOptions(String warehouseId);

    List<CostContract> listRevisions(String contractNo);
}
