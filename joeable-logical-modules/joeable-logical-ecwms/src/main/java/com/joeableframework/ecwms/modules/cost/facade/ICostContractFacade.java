package com.joeableframework.ecwms.modules.cost.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractActionParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractAuditParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractCreateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractEnabledParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractPageQuery;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractUpdateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostContractDetail;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostContractOption;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostContractPeriod;

import java.time.LocalDate;
import java.util.List;

public interface ICostContractFacade {

    R<PageResult<CostContractDetail>> doPageGrid(CostContractPageQuery query);

    R<CostContractDetail> doGetById(String costContractId);

    R<List<CostContractOption>> doOptions(String warehouseId);

    R<PageResult<BaseOption>> doPartners(BaseOptionQuery query);

    R<CostContractPeriod> doPeriods(String costContractId, LocalDate date);

    R<String> doCreate(CostContractCreateParam param);

    R<String> doUpdateById(CostContractUpdateParam param);

    R<Void> doEnabledById(CostContractEnabledParam param);

    R<Void> doAuditById(CostContractAuditParam param);

    R<Void> doDeleteById(CostContractActionParam param);

    R<String> doRevise(CostContractActionParam param);
}
