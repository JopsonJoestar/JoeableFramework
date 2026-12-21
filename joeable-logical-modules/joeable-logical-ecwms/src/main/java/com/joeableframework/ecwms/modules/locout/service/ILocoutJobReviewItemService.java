package com.joeableframework.ecwms.modules.locout.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.ReviewRow;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobReviewItem;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockChargeActivity;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface ILocoutJobReviewItemService extends ICrudService<LocoutJobReviewItem> {

    PageResult<ReviewRow> listReviews(ExecutionPageQuery query);

    PageResult<ReviewRow> listCandidates(ExecutionPageQuery query);

    List<StockChargeActivity> listChargeReviews(String warehouseId, String entrusterId);
}
