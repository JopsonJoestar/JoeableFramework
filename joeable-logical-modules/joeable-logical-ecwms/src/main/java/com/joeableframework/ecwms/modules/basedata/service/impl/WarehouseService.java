package com.joeableframework.ecwms.modules.basedata.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehousePageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.mapper.WarehouseMapper;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class WarehouseService extends CrudService<WarehouseMapper, Warehouse> implements IWarehouseService {

    @Override
    public boolean existsInboundReference(String warehouseId) {
        return getBaseMapper().existsInboundReference(warehouseId);
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<Warehouse> listPage(WarehousePageQuery query) {
        return listPage(query, Wrappers.<Warehouse>lambdaQuery()
                .eq(query.getSysOrgId() != null, Warehouse::getSysOrgId, query.getSysOrgId())
                .apply(StrUtil.isNotBlank(query.getWarehouseCode()), "LOCATE({0}, warehouse_code) > 0", query.getWarehouseCode())
                .apply(StrUtil.isNotBlank(query.getWarehouseName()), "LOCATE({0}, warehouse_name) > 0", query.getWarehouseName())
                .eq(query.getEnabled() != null, Warehouse::getEnabled, query.getEnabled())
                .orderByAsc(Warehouse::getWarehouseCode, Warehouse::getWarehouseId));
    }

    @Override
    public boolean updateEnabledById(Warehouse warehouse, Boolean enabled) {
        return updateFieldsById(warehouse, fields -> fields.set(Warehouse::getEnabled, enabled));
    }

    @Override
    public boolean existsByWarehouseCode(String warehouseCode) {
        return exists(Wrappers.<Warehouse>lambdaQuery().eq(Warehouse::getWarehouseCode, warehouseCode));
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<BaseOption> listOptions(BaseOptionQuery query) {
        var page = getBaseMapper().selectOptions(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }
}
