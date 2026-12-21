package com.joeableframework.ecwms.modules.locout.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobTaskPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;
import com.joeableframework.ecwms.modules.locout.mapper.LocoutJobTaskItemMapper;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobTaskItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

@Service
public class LocoutJobTaskItemService extends CrudService<LocoutJobTaskItemMapper, LocoutJobTaskItem> implements ILocoutJobTaskItemService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<LocoutJobTaskItem> listPage(LocoutJobTaskPageQuery query) {
        var page = getBaseMapper().selectPageGrid(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    public List<LocoutJobTaskItem> listByJobIds(Collection<String> jobIds) {
        if (jobIds.isEmpty()) {
            return List.of();
        }
        return list(Wrappers.<LocoutJobTaskItem>lambdaQuery()
                .in(LocoutJobTaskItem::getLocoutJobId, jobIds).orderByAsc(LocoutJobTaskItem::getLineNo));
    }

    @Override
    public void saveByJobId(String jobId, List<LocoutJobTaskItem> items, boolean edit) {
        if (edit) {
            deleteByJobId(jobId);
        }
        items.forEach(item -> item.setLocoutJobId(jobId));
        if (!saveBatch(items)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
    }

    @Override
    public void deleteByJobId(String jobId) {
        if (!delete(Wrappers.<LocoutJobTaskItem>lambdaQuery()
                .eq(LocoutJobTaskItem::getLocoutJobId, jobId))) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    @Override
    public void updateStatus(List<LocoutJobTaskItem> tasks, LocoutStatusEnum status) {
        for (var task : tasks) {
            task.setLocoutStatus(status);
            if (!updateById(task)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
    }
}
