package com.joeableframework.ecwms.modules.cost.service;

import com.joeableframework.ecwms.modules.analysis.domain.AnalysisScope;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.analysis.domain.dto.result.AnalysisRow;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillPageQuery;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillRow;
import com.joeableframework.ecwms.modules.cost.domain.entity.Cost;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ICostService extends ICrudService<Cost> {

    PageResult<BillRow> listPage(BillPageQuery query);

    Optional<BillRow> getBillById(String costId);

    List<BillRow> listAdjustments(String originalCostId);

    Optional<Cost> getNormalBill(String contractId, LocalDateTime start, LocalDateTime end);

    Optional<Cost> getByExecution(String contractId, String key);

    String getNextNumber(String warehouseCode, String timeZone);

    PageResult<AnalysisRow> listRevenue(AnalysisQuery query, AnalysisScope scope);
}
