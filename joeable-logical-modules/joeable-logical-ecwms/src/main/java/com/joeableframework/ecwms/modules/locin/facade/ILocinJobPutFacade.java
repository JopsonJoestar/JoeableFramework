package com.joeableframework.ecwms.modules.locin.facade;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.CancelPutawayParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.PutawayParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.PendingPutaway;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.PutRecord;

import java.util.List;

public interface ILocinJobPutFacade {

    R<List<PendingPutaway>> doPendingPutaway(String locinJobId, String barcode);

    R<List<PutRecord>> doRecords(String locinJobId);

    R<String> doPutaway(PutawayParam param);

    R<Void> doCancelPutaway(CancelPutawayParam param);
}
