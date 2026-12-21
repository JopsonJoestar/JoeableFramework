package com.joeableframework.ecwms.modules.locin.facade;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.CancelReceiptParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.ForceCompleteParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.ReceiveParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.BinScan;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.ReceiptRecord;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.TaskScan;

import java.util.List;

public interface ILocinJobActFacade {

    R<List<TaskScan>> doScanSku(String locinJobId, String barcode);

    R<List<TaskScan>> doScanPallet(String locinJobId, String palletNo);

    R<BinScan> doScanBin(String locinJobId, String barcode);

    R<BinScan> doScanBinByWarehouse(String warehouseId, String barcode);

    R<List<ReceiptRecord>> doRecords(String locinJobId);

    R<String> doReceive(ReceiveParam param);

    R<Void> doForceComplete(ForceCompleteParam param);

    R<Void> doCancelReceipt(CancelReceiptParam param);
}
