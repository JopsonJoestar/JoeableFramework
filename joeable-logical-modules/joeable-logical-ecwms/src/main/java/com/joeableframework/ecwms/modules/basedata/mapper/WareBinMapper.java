package com.joeableframework.ecwms.modules.basedata.mapper;

import com.joeableframework.ecwms.modules.analysis.domain.AnalysisScope;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.analysis.domain.dto.result.AnalysisRow;
import java.util.List;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaPosition;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface WareBinMapper extends CrudMapper<WareBin> {

    boolean existsLocinOrStockReference(@Param("wareBinId") String wareBinId);

    Page<BaseOption> selectOptions(Page<BaseOption> page, @Param("query") BaseOptionQuery query);

    Page<PdaPosition> selectPositions(Page<PdaPosition> page, @Param("q") StockPageQuery query);

    List<AnalysisRow> selectUtilization(Page<AnalysisRow> page, @Param("q") AnalysisQuery query,
                                      @Param("r") AnalysisScope scope);
}
