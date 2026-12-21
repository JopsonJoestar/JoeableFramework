package com.joeableframework.ecwms.modules.locner.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.common.number.DocumentNumberGenerator;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.LocnerCountPageQuery;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCount;
import com.joeableframework.ecwms.modules.locner.mapper.LocnerCountMapper;
import com.joeableframework.ecwms.modules.locner.service.ILocnerCountService;
import com.joeableframework.mybatisplus.service.CrudService;
import com.joeableframework.security.util.SecurityUtil;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class LocnerCountService extends CrudService<LocnerCountMapper, LocnerCount> implements ILocnerCountService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<LocnerCount> listPage(LocnerCountPageQuery query) {
        if (query.getPending() != null) {
            Page<LocnerCount> page = Page.of(query.getPage(), query.getPageSize());
            page.setOptimizeCountSql(false);
            getBaseMapper().selectPending(page, query, SecurityUtil.requireLoginUser().getSysUserId());
            return new PageResult<>(page.getRecords(), page.getTotal());
        }
        return listPage(query, Wrappers.<LocnerCount>lambdaQuery()
                .isNull(LocnerCount::getParentCountId)
                .eq(query.getWarehouseId() != null, LocnerCount::getWarehouseId, query.getWarehouseId())
                .eq(query.getLocnerCountType() != null, LocnerCount::getLocnerCountType, query.getLocnerCountType())
                .eq(query.getLocnerCountMethod() != null, LocnerCount::getLocnerCountMethod, query.getLocnerCountMethod())
                .eq(query.getLocnerCountStatus() != null, LocnerCount::getLocnerCountStatus, query.getLocnerCountStatus())
                .like(StrUtil.isNotBlank(query.getLocnerCountNo()), LocnerCount::getLocnerCountNo, query.getLocnerCountNo())
                .orderByDesc(LocnerCount::getCreateTime, LocnerCount::getLocnerCountId));
    }

    @Override
    public String getNextNumber(Warehouse warehouse) {
        return DocumentNumberGenerator.next("CT", warehouse.getWarehouseCode(), warehouse.getTimeZone(), getBaseMapper()::selectLastNumber);
    }

    @Override
    public List<String> listChangedStockIds(LocnerCount count) {
        return getBaseMapper().selectChangedStockIds(count);
    }

    @Override
    public boolean existsLockedBin(String warehouseId, String wareBinId) {
        return getBaseMapper().existsLockedBin(warehouseId, wareBinId);
    }

    @Override
    public Optional<LocnerCount> getRootForUpdate(String warehouseId, String id) {
        return getOneOpt(Wrappers.<LocnerCount>lambdaQuery()
                .eq(LocnerCount::getLocnerCountId, id).eq(LocnerCount::getWarehouseId, warehouseId)
                .isNull(LocnerCount::getParentCountId).last("FOR UPDATE"));
    }
}
