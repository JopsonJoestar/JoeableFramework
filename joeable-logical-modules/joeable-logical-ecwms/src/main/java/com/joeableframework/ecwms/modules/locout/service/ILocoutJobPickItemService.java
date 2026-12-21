package com.joeableframework.ecwms.modules.locout.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.PickRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.ReviewCode;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobPickItem;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface ILocoutJobPickItemService extends ICrudService<LocoutJobPickItem> {

    PageResult<PickRow> listPicks(ExecutionPageQuery query);

    List<PickRow> listJobPicks(ExecutionPageQuery query);

    List<ReviewCode> listReviewCodes(String jobId);
}
