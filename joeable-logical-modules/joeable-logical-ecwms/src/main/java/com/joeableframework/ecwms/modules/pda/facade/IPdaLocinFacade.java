package com.joeableframework.ecwms.modules.pda.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.ForceCompleteParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.PutawayParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.ReceiveParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.BinScan;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.PendingPutaway;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.TaskScan;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinWorkPageQuery;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaJob;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaWarehouse;

import java.util.List;

public interface IPdaLocinFacade {

    R<List<PdaWarehouse>> doWarehouses();

    R<PageResult<PdaJob>> doJobs(LocinWorkPageQuery query);

    R<PdaJob> doScanJob(String warehouseId, String locinJobNo);

    R<List<TaskScan>> doScanSku(String locinJobId, String barcode);

    R<List<TaskScan>> doScanPallet(String locinJobId, String palletNo);

    R<BinScan> doScanBin(String warehouseId, String barcode);

    R<String> doReceive(ReceiveParam param);

    R<Void> doForceComplete(ForceCompleteParam param);

    R<List<PendingPutaway>> doPendingPutaway(String locinJobId, String barcode, String palletNo);

    R<String> doPutaway(PutawayParam param);

    R<List<?>> doRecords(String locinJobId, String type);
}
