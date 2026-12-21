package com.joeableframework.ecwms.modules.locout.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ReviewAutoParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ReviewCancelParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ReviewConfirmParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.ReviewDetail;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.ReviewRow;

public interface ILocoutReviewFacade {

    PageResult<ReviewRow> doPageGrid(ExecutionPageQuery param);

    ReviewDetail doScanJob(String warehouseId, String locoutJobNo);

    void doConfirm(ReviewConfirmParam param);

    void doAuto(ReviewAutoParam param);

    void doCancel(ReviewCancelParam param);
}
