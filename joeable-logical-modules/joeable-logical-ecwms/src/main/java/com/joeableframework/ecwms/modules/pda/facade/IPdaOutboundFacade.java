package com.joeableframework.ecwms.modules.pda.facade;

import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.pda.domain.dto.param.PdaPickQuery;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaOutbound;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaVehicle;

public interface IPdaOutboundFacade {

    R<PdaOutbound> doScanPick(PdaPickQuery query);

    R<PdaOutbound> doScanReview(String warehouseId, String number);

    R<PdaOutbound> doScanLoad(String warehouseId, String number);

    R<PdaVehicle> doVehicle(String vehicleNo);
}
