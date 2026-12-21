package com.joeableframework.ecwms.modules.cost.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillActionParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillAdjustParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillManualParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillPageQuery;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillDetail;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillManualOption;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillRow;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillTrace;

import java.time.LocalDate;
import java.util.List;

public interface IBillFacade {

    PageResult<BillRow> doPageGrid(BillPageQuery param);

    BillDetail doGetById(String costId);

    BillTrace doTrace(String costItemId);

    List<BillManualOption> doManualOptions(String costContractId, LocalDate date);

    String doManual(BillManualParam param);

    String doAdjust(BillAdjustParam param);

    void doAuditById(BillActionParam param);

    void doReconcile(BillActionParam param);

    void doDispute(BillActionParam param);

    void doConfirm(BillActionParam param);

    void doCancel(BillActionParam param);
}
