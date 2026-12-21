package com.joeableframework.ecwms.modules.stock.mapper;

import com.joeableframework.ecwms.modules.analysis.domain.AnalysisScope;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.analysis.domain.dto.result.AnalysisRow;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.stock.domain.StockReportScope;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockReportQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockReportRow;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRow;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StockItemMapper extends CrudMapper<StockItem> {

    Page<StockRow> selectSummary(Page<StockRow> page, @Param("q") StockPageQuery query);

    Page<StockRow> selectDetails(Page<StockRow> page, @Param("q") StockPageQuery query);

    List<StockRow> selectMoveSummary(@Param("q") StockPageQuery query, @Param("skuIds") List<String> skuIds);

    List<StockRow> selectMoveDetails(@Param("ids") List<String> ids);

    List<StockRow> selectMoveTotals(@Param("q") StockPageQuery query);

    List<StockRow> selectTotals(@Param("q") StockPageQuery query);

    List<StockReportRow> selectReport(Page<StockReportRow> page, @Param("q") StockReportQuery query,
                                      @Param("r") StockReportScope scope);

    List<AnalysisRow> selectInventory(Page<AnalysisRow> page, @Param("q") AnalysisQuery query,
                                      @Param("r") AnalysisScope scope);

    List<AnalysisRow> selectRisk(Page<AnalysisRow> page, @Param("q") AnalysisQuery query,
                                      @Param("r") AnalysisScope scope);
}
