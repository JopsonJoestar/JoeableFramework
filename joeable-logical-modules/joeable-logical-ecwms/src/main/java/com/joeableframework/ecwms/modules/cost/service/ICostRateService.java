package com.joeableframework.ecwms.modules.cost.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRatePageQuery;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRate;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.time.LocalDateTime;

public interface ICostRateService extends ICrudService<CostRate> {

    PageResult<CostRate> listPage(CostRatePageQuery query, boolean options);

    boolean existsByRateNo(String rateNo);

    CostRate lock(String costRateId);

    boolean updateAuditById(CostRate entity, String auditId, LocalDateTime auditTime);

    boolean updateEnabledById(CostRate entity, Boolean enabled);
}
