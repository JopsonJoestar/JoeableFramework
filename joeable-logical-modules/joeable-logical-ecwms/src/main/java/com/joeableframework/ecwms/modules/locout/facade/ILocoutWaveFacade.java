package com.joeableframework.ecwms.modules.locout.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.WaveAuditParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.WaveCancelParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.WaveGroupParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.PickRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.WaveJobRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.WavePreview;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.WaveRow;

import java.util.List;

public interface ILocoutWaveFacade {

    PageResult<WaveRow> doPageGrid(ExecutionPageQuery param);

    PageResult<WaveJobRow> doListCandidates(ExecutionPageQuery param);

    List<WavePreview> doPreview(WaveGroupParam param);

    List<String> doCreate(WaveGroupParam param);

    void doAuditById(WaveAuditParam param);

    void doCancel(WaveCancelParam param);

    List<PickRow> doListPickItems(String warehouseId, String locoutJobWaveId);
}
