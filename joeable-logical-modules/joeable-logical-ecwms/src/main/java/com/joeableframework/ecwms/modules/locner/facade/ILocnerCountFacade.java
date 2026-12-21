package com.joeableframework.ecwms.modules.locner.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountActionParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountRecordParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountRecountParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountSettleParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.LocnerCountCreateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.LocnerCountPageQuery;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.LocnerCountUpdateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.CountOption;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.LocnerCountDetail;
import java.util.List;

public interface ILocnerCountFacade {

    R<PageResult<LocnerCountDetail>> doPageGrid(LocnerCountPageQuery query);

    R<LocnerCountDetail> doGetById(String locnerCountId, String barcode);

    R<String> doCreate(LocnerCountCreateParam param);

    R<String> doUpdateById(LocnerCountUpdateParam param);

    R<Void> doPlan(CountActionParam param);

    R<LocnerCountDetail> doClaim(CountActionParam param);

    R<LocnerCountDetail> doRecord(CountRecordParam param);

    R<LocnerCountDetail> doRecount(CountRecountParam param);

    R<LocnerCountDetail> doSettle(CountSettleParam param);

    R<Void> doCancel(CountActionParam param);

    R<List<LocnerCountDetail>> doTasks(String warehouseId);

    R<LocnerCountDetail> doDetail(String locnerCountId, String barcode);

    R<List<CountOption>> doOptions(String locnerCountId, String barcode);
}
