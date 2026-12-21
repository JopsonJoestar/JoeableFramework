package com.joeableframework.ecwms.modules.cost.mapper;

import com.joeableframework.ecwms.modules.analysis.domain.AnalysisScope;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.analysis.domain.dto.result.AnalysisRow;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillPageQuery;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillRow;
import com.joeableframework.ecwms.modules.cost.domain.entity.Cost;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface CostMapper extends CrudMapper<Cost> {

    Page<BillRow> selectPageGrid(Page<BillRow> page, @Param("q") BillPageQuery query);

    Optional<BillRow> selectBillById(@Param("id") String costId);

    List<BillRow> selectAdjustments(@Param("id") String originalCostId);

    Optional<Cost> selectByExecution(@Param("contractId") String contractId, @Param("key") String key);

    String selectLastNumber(@Param("prefix") String prefix);

    List<AnalysisRow> selectRevenue(Page<AnalysisRow> page, @Param("q") AnalysisQuery query,
                                      @Param("r") AnalysisScope scope);
}
