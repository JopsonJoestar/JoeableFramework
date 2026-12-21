package com.joeableframework.ecwms.modules.basedata.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZonePageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareZone;
import com.joeableframework.ecwms.modules.basedata.mapper.WareZoneMapper;
import com.joeableframework.ecwms.modules.basedata.service.IWareZoneService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WareZoneService extends CrudService<WareZoneMapper, WareZone> implements IWareZoneService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<WareZone> listPage(WareZonePageQuery query) {
        return listPage(query, Wrappers.<WareZone>lambdaQuery()
                .eq(WareZone::getWarehouseId, query.getWarehouseId())
                .apply(StrUtil.isNotBlank(query.getKeyword()),
                        "(LOCATE({0}, ware_zone_code) > 0 OR LOCATE({0}, ware_zone_name) > 0)", query.getKeyword())
                .apply(StrUtil.isNotBlank(query.getWareZoneCode()), "LOCATE({0}, ware_zone_code) > 0", query.getWareZoneCode())
                .apply(StrUtil.isNotBlank(query.getWareZoneName()), "LOCATE({0}, ware_zone_name) > 0", query.getWareZoneName())
                .eq(query.getEnabled() != null, WareZone::getEnabled, query.getEnabled())
                .orderByAsc(WareZone::getWareZoneCode, WareZone::getWareZoneId));
    }

    @Override
    public boolean updateEnabledById(WareZone wareZone, Boolean enabled) {
        return updateFieldsById(wareZone, fields -> fields.set(WareZone::getEnabled, enabled));
    }

    @Override
    public boolean existsByWarehouseIdAndWareZoneCode(String warehouseId, String wareZoneCode) {
        return exists(Wrappers.<WareZone>lambdaQuery().eq(WareZone::getWarehouseId, warehouseId)
                .eq(WareZone::getWareZoneCode, wareZoneCode));
    }

    @Override
    public boolean existsByWarehouseId(String warehouseId) {
        return exists(Wrappers.<WareZone>lambdaQuery().eq(WareZone::getWarehouseId, warehouseId));
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<BaseOption> listOptions(BaseOptionQuery query) {
        var page = getBaseMapper().selectOptions(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    public List<WareZone> listByWarehouse(String warehouseId, boolean lock) {
        return list(Wrappers.<WareZone>lambdaQuery().eq(WareZone::getWarehouseId, warehouseId)
                .orderByAsc(WareZone::getWareZoneId).last(lock, "FOR UPDATE"));
    }
}
