package com.joeableframework.ecwms.modules.locout.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.WaveJobRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.WaveRow;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobWave;
import com.joeableframework.mybatisplus.service.ICrudService;

public interface ILocoutJobWaveService extends ICrudService<LocoutJobWave> {

    PageResult<WaveRow> listWaves(ExecutionPageQuery query);

    PageResult<WaveJobRow> listCandidates(ExecutionPageQuery query);

    String getNextNumber(String warehouseCode, String timeZone);
}
