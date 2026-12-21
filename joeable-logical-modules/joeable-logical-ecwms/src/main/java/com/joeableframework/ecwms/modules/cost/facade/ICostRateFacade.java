package com.joeableframework.ecwms.modules.cost.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateActionParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateAuditParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateCreateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateEnabledParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRatePageQuery;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateSimulateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateUpdateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostRateDetail;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostRateOption;
import com.joeableframework.ecwms.modules.cost.engine.pricing.CostPriceEngine;

public interface ICostRateFacade {

    R<PageResult<CostRateDetail>> doPageGrid(CostRatePageQuery query);

    R<CostRateDetail> doGetById(String costRateId);

    R<PageResult<CostRateOption>> doOptions(CostRatePageQuery query);

    R<String> doCreate(CostRateCreateParam param);

    R<String> doUpdateById(CostRateUpdateParam param);

    R<Void> doEnabledById(CostRateEnabledParam param);

    R<Void> doAuditById(CostRateAuditParam param);

    R<Void> doDeleteById(CostRateActionParam param);

    R<CostPriceEngine.Price> doSimulate(CostRateSimulateParam param);
}
