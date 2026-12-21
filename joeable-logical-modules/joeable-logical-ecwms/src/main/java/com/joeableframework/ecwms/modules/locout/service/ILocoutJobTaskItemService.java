package com.joeableframework.ecwms.modules.locout.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobTaskPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;
import com.joeableframework.mybatisplus.service.ICrudService;

public interface ILocoutJobTaskItemService extends ICrudService<LocoutJobTaskItem> {

    PageResult<LocoutJobTaskItem> listPage(LocoutJobTaskPageQuery query);
}
