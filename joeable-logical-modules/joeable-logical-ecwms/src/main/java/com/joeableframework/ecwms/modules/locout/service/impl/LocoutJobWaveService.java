package com.joeableframework.ecwms.modules.locout.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.common.number.DocumentNumberGenerator;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.WaveJobRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.WaveRow;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobWave;
import com.joeableframework.ecwms.modules.locout.mapper.LocoutJobWaveMapper;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobWaveService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class LocoutJobWaveService extends CrudService<LocoutJobWaveMapper, LocoutJobWave> implements ILocoutJobWaveService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<WaveRow> listWaves(ExecutionPageQuery query) {
        var page = getBaseMapper().selectWaves(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<WaveJobRow> listCandidates(ExecutionPageQuery query) {
        var page = getBaseMapper().selectCandidates(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    public String getNextNumber(String warehouseCode, String timeZone) {
        return DocumentNumberGenerator.next("WV", warehouseCode, timeZone, getBaseMapper()::selectLastNumber);
    }
}
