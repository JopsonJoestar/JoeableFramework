package com.joeableframework.ecwms.modules.cost.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.RentPageQuery;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.RentPreviewParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.RentRow;

import java.util.List;

public interface IRentFacade {

    PageResult<RentRow> doPageGrid(RentPageQuery query);

    RentRow doDetail(String costRentDayId);

    List<RentRow> doPreview(RentPreviewParam param);

    List<RentRow> doRecalculate(RentPreviewParam param);
}
