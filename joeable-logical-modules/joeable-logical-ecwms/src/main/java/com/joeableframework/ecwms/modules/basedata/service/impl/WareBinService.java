package com.joeableframework.ecwms.modules.basedata.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisScope;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisView;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.analysis.domain.dto.result.AnalysisRow;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.mapper.WareBinMapper;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaPosition;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockPageQuery;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Set;

@Service
public class WareBinService extends CrudService<WareBinMapper, WareBin> implements IWareBinService {

    @Override
    public List<WareBin> listByScanCode(String warehouseId, String code, boolean enabledOnly) {
        return list(Wrappers.<WareBin>lambdaQuery().eq(WareBin::getWarehouseId, warehouseId)
                .eq(enabledOnly, WareBin::getEnabled, true)
                .and(it -> it.eq(WareBin::getWareBinCode, code).or().eq(WareBin::getWareBinBarcode, code)));
    }

    @Override
    public boolean existsLocinOrStockReference(String wareBinId) {
        return getBaseMapper().existsLocinOrStockReference(wareBinId);
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<WareBin> listPage(WareBinPageQuery query) {
        return listPage(query, Wrappers.<WareBin>lambdaQuery()
                .eq(WareBin::getWarehouseId, query.getWarehouseId())
                .eq(query.getWareZoneId() != null, WareBin::getWareZoneId, query.getWareZoneId())
                .eq(query.getWareBinType() != null, WareBin::getWareBinType, query.getWareBinType())
                .apply(StrUtil.isNotBlank(query.getWareBinBarcode()), "LOCATE({0}, ware_bin_barcode) = 1", query.getWareBinBarcode())
                .apply(StrUtil.isNotBlank(query.getWareBinCode()), "LOCATE({0}, ware_bin_code) = 1", query.getWareBinCode())
                .apply(StrUtil.isNotBlank(query.getWareBinName()), "LOCATE({0}, ware_bin_name) > 0", query.getWareBinName())
                .eq(query.getEnabled() != null, WareBin::getEnabled, query.getEnabled())
                .orderByAsc(WareBin::getWareBinCode, WareBin::getWareBinId));
    }

    @Override
    public boolean updateEnabledById(WareBin wareBin, Boolean enabled) {
        return updateFieldsById(wareBin, fields -> fields.set(WareBin::getEnabled, enabled));
    }

    @Override
    public boolean existsByWareZoneId(String wareZoneId) {
        return exists(Wrappers.<WareBin>lambdaQuery().eq(WareBin::getWareZoneId, wareZoneId));
    }

    @Override
    public List<WareBin> listConflicts(String warehouseId, Collection<String> codes, Collection<String> barcodes, String excludedId) {
        return list(Wrappers.<WareBin>lambdaQuery()
                .select(WareBin::getWareBinCode, WareBin::getWareBinBarcode)
                .eq(WareBin::getWarehouseId, warehouseId)
                .ne(excludedId != null, WareBin::getWareBinId, excludedId)
                .and(items -> items.in(WareBin::getWareBinCode, codes)
                        .or(!barcodes.isEmpty()).in(!barcodes.isEmpty(), WareBin::getWareBinBarcode, barcodes)));
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<BaseOption> listOptions(BaseOptionQuery query) {
        var page = getBaseMapper().selectOptions(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<PdaPosition> listPositions(StockPageQuery query) {
        var page = getBaseMapper().selectPositions(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<AnalysisRow> listUtilization(AnalysisQuery query, AnalysisScope scope) {
        Page<AnalysisRow> page = scope.getView() == AnalysisView.BIN_DETAILS || scope.getView() == AnalysisView.BIN_PAGE
                ? Page.of(query.getPage(), query.getPageSize()) : null;
        if (page != null) {
            page.setOptimizeCountSql(false);
        }
        var rows = getBaseMapper().selectUtilization(page, query, scope);
        return new PageResult<>(rows, page == null ? rows.size() : page.getTotal());
    }

    @Override
    public List<WareBin> listByWarehouse(String warehouseId, Set<String> targets, boolean lock) {
        return list(Wrappers.<WareBin>lambdaQuery().eq(WareBin::getWarehouseId, warehouseId)
                .in(!targets.isEmpty(), WareBin::getWareBinId, targets)
                .orderByAsc(WareBin::getWareBinId).last(lock, "FOR UPDATE"));
    }
}
