package com.joeableframework.ecwms.modules.locout.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.common.number.DocumentNumberGenerator;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LoadItemRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LoadRow;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutLoad;
import com.joeableframework.ecwms.modules.locout.mapper.LocoutLoadMapper;
import com.joeableframework.ecwms.modules.locout.service.ILocoutLoadService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LocoutLoadService extends CrudService<LocoutLoadMapper, LocoutLoad> implements ILocoutLoadService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<LoadRow> listLoads(ExecutionPageQuery query) {
        var page = getBaseMapper().selectLoads(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public List<LoadItemRow> listLoadItems(String id) {
        return getBaseMapper().selectLoadItems(id);
    }

    @Override
    public String getNextNumber(String warehouseCode, String timeZone) {
        return DocumentNumberGenerator.next("LD", warehouseCode, timeZone, getBaseMapper()::selectLastNumber);
    }
}
