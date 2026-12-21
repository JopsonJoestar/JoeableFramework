package com.joeableframework.ecwms.modules.cost.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.common.enums.CostStatusEnum;
import com.joeableframework.ecwms.common.enums.CostTypeEnum;
import com.joeableframework.ecwms.common.number.DocumentNumberGenerator;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisScope;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisView;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.analysis.domain.dto.result.AnalysisRow;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillPageQuery;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillRow;
import com.joeableframework.ecwms.modules.cost.domain.entity.Cost;
import com.joeableframework.ecwms.modules.cost.mapper.CostMapper;
import com.joeableframework.ecwms.modules.cost.service.ICostService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class CostService extends CrudService<CostMapper, Cost>
        implements ICostService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<BillRow> listPage(BillPageQuery query) {
        var page = getBaseMapper().selectPageGrid(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public Optional<BillRow> getBillById(String costId) {
        return getBaseMapper().selectBillById(costId);
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public List<BillRow> listAdjustments(String originalCostId) {
        return getBaseMapper().selectAdjustments(originalCostId);
    }

    @Override
    public Optional<Cost> getNormalBill(String contractId, LocalDateTime start, LocalDateTime end) {
        return getOneOpt(Wrappers.<Cost>lambdaQuery()
                .eq(Cost::getCostContractId, contractId)
                .eq(Cost::getCostType, CostTypeEnum.NORMAL).ne(Cost::getCostStatus, CostStatusEnum.VOID)
                .eq(Cost::getCostStartTime, start).eq(Cost::getCostEndTime, end));
    }

    @Override
    public Optional<Cost> getByExecution(String contractId, String key) {
        return getBaseMapper().selectByExecution(contractId, key);
    }

    @Override
    public String getNextNumber(String warehouseCode, String timeZone) {
        return DocumentNumberGenerator.next("FC", warehouseCode, timeZone, getBaseMapper()::selectLastNumber);
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<AnalysisRow> listRevenue(AnalysisQuery query, AnalysisScope scope) {
        Page<AnalysisRow> page = scope.getView() == AnalysisView.COST_PAGE
                ? Page.of(query.getPage(), query.getPageSize()) : null;
        if (page != null) {
            page.setOptimizeCountSql(false);
        }
        var rows = getBaseMapper().selectRevenue(page, query, scope);
        return new PageResult<>(rows, page == null ? rows.size() : page.getTotal());
    }
}
