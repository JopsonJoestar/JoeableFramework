package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisScope;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.analysis.domain.dto.result.AnalysisRow;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaPosition;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface IWareBinService extends ICrudService<WareBin> {

    List<WareBin> listByScanCode(String warehouseId, String code, boolean enabledOnly);

    boolean existsLocinOrStockReference(String wareBinId);

    PageResult<WareBin> listPage(WareBinPageQuery query);

    boolean updateEnabledById(WareBin wareBin, Boolean enabled);

    boolean existsByWareZoneId(String wareZoneId);

    List<WareBin> listConflicts(String warehouseId, Collection<String> codes, Collection<String> barcodes, String excludedId);

    PageResult<BaseOption> listOptions(BaseOptionQuery query);

    PageResult<PdaPosition> listPositions(StockPageQuery query);

    PageResult<AnalysisRow> listUtilization(AnalysisQuery query, AnalysisScope scope);

    List<WareBin> listByWarehouse(String warehouseId, Set<String> targets, boolean lock);
}
