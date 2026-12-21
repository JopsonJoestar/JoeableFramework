package com.joeableframework.ecwms.modules.stock.mapper;

import com.joeableframework.ecwms.modules.analysis.domain.AnalysisScope;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.analysis.domain.dto.result.AnalysisRow;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.stock.domain.StockReportScope;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockReportQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockReportRow;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockChargeActivity;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEventItem;
import com.joeableframework.mybatisplus.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StockEventItemMapper extends BaseMapper<StockEventItem> {

    Page<StockRow> selectEvents(Page<StockRow> page, @Param("q") StockPageQuery query);

    List<StockChargeActivity> selectChargeActivities(@Param("warehouseId") String warehouseId,
                                                     @Param("entrusterId") String entrusterId);

    List<StockReportRow> selectReport(Page<StockReportRow> page, @Param("q") StockReportQuery query,
                                      @Param("r") StockReportScope scope);

    List<AnalysisRow> selectOperations(Page<AnalysisRow> page, @Param("q") AnalysisQuery query,
                                      @Param("r") AnalysisScope scope);

    List<AnalysisRow> selectTurnover(Page<AnalysisRow> page, @Param("q") AnalysisQuery query,
                                      @Param("r") AnalysisScope scope);

    List<AnalysisRow> selectMovement(Page<AnalysisRow> page, @Param("q") AnalysisQuery query,
                                      @Param("r") AnalysisScope scope);
}
