package com.joeableframework.ecwms.modules.pda.facade;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.pda.domain.dto.param.PdaPickQuery;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaLocout;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaVehicle;

public interface IPdaLocoutFacade {

    R<PdaLocout> doScanPick(PdaPickQuery query);

    R<PdaLocout> doScanReview(String warehouseId, String number);

    R<PdaLocout> doScanLoad(String warehouseId, String number);

    R<PdaVehicle> doVehicle(String vehicleNo);
}
