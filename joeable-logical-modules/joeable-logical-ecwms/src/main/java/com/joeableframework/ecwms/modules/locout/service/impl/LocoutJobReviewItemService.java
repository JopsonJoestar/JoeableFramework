package com.joeableframework.ecwms.modules.locout.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.ReviewRow;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobReviewItem;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockChargeActivity;
import com.joeableframework.ecwms.modules.locout.mapper.LocoutJobReviewItemMapper;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobReviewItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LocoutJobReviewItemService extends CrudService<LocoutJobReviewItemMapper, LocoutJobReviewItem> implements ILocoutJobReviewItemService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<ReviewRow> listReviews(ExecutionPageQuery query) {
        var page = getBaseMapper().selectReviews(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<ReviewRow> listCandidates(ExecutionPageQuery query) {
        var page = getBaseMapper().selectCandidates(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public List<StockChargeActivity> listChargeReviews(String warehouseId, String entrusterId) {
        return getBaseMapper().selectChargeReviews(warehouseId, entrusterId);
    }
}
