package com.joeableframework.ecwms.modules.locout.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.common.number.DocumentNumberGenerator;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.mapper.LocoutJobMapper;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class LocoutJobService extends CrudService<LocoutJobMapper, LocoutJob> implements ILocoutJobService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<LocoutJob> listPage(LocoutJobPageQuery query) {
        var page = getBaseMapper().selectPageGrid(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    public String getNextNumber(String warehouseCode, String timeZone) {
        return DocumentNumberGenerator.next("OJ", warehouseCode, timeZone, getBaseMapper()::selectLastNumber);
    }

    @Override
    public Optional<LocoutJob> getByIdForUpdate(String locoutJobId) {
        return getOneOpt(Wrappers.<LocoutJob>lambdaQuery()
                .eq(LocoutJob::getLocoutJobId, locoutJobId).last("FOR UPDATE"));
    }

    @Override
    public boolean clearWave(LocoutJob job) {
        return updateFieldsById(job, fields -> fields.set(LocoutJob::getLocoutJobWaveId, null)
                .set(LocoutJob::getWaveOrder, null));
    }
}
