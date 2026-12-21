package com.joeableframework.ecwms.modules.locin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.common.number.DocumentNumberGenerator;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinJobPageQuery;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinWorkPageQuery;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.mapper.LocinJobMapper;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class LocinJobService extends CrudService<LocinJobMapper, LocinJob> implements ILocinJobService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<LocinJob> listPage(LocinJobPageQuery query) {
        var page = getBaseMapper().selectPageGrid(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<LocinJob> listPending(LocinWorkPageQuery query) {
        var page = getBaseMapper().selectPending(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    public String getNextNumber(String warehouseCode, String timeZone) {
        return DocumentNumberGenerator.next("IJ", warehouseCode, timeZone, getBaseMapper()::selectLastNumber);
    }

    @Override
    public Optional<LocinJob> getByIdForUpdate(String locinJobId) {
        return getOneOpt(Wrappers.<LocinJob>lambdaQuery()
                .eq(LocinJob::getLocinJobId, locinJobId).last("FOR UPDATE"));
    }
}
