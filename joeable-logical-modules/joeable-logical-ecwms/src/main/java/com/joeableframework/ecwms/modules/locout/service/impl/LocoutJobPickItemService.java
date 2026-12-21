package com.joeableframework.ecwms.modules.locout.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.PickRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.ReviewCode;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobPickItem;
import com.joeableframework.ecwms.modules.locout.mapper.LocoutJobPickItemMapper;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobPickItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LocoutJobPickItemService extends CrudService<LocoutJobPickItemMapper, LocoutJobPickItem> implements ILocoutJobPickItemService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<PickRow> listPicks(ExecutionPageQuery query) {
        var page = getBaseMapper().selectPicks(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public List<PickRow> listJobPicks(ExecutionPageQuery query) {
        return getBaseMapper().selectJobPicks(query);
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public List<ReviewCode> listReviewCodes(String jobId) {
        return getBaseMapper().selectReviewCodes(jobId);
    }
}
