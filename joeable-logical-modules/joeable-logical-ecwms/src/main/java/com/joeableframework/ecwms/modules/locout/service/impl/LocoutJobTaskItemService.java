package com.joeableframework.ecwms.modules.locout.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobTaskPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;
import com.joeableframework.ecwms.modules.locout.mapper.LocoutJobTaskItemMapper;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobTaskItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class LocoutJobTaskItemService extends CrudService<LocoutJobTaskItemMapper, LocoutJobTaskItem> implements ILocoutJobTaskItemService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<LocoutJobTaskItem> listPage(LocoutJobTaskPageQuery query) {
        var page = getBaseMapper().selectPageGrid(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }
}
