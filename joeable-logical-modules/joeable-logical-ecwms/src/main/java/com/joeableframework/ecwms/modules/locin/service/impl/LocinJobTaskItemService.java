package com.joeableframework.ecwms.modules.locin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import com.joeableframework.ecwms.modules.locin.mapper.LocinJobTaskItemMapper;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobTaskItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

@Service
public class LocinJobTaskItemService extends CrudService<LocinJobTaskItemMapper, LocinJobTaskItem> implements ILocinJobTaskItemService {

    @Override
    public List<LocinJobTaskItem> listByJobIds(Collection<String> jobIds) {
        if (jobIds.isEmpty()) {
            return List.of();
        }
        return list(Wrappers.<LocinJobTaskItem>lambdaQuery()
                .in(LocinJobTaskItem::getLocinJobId, jobIds).orderByAsc(LocinJobTaskItem::getLineNo));
    }

    @Override
    public void saveByJobId(String jobId, List<LocinJobTaskItem> items, boolean edit) {
        if (edit) {
            deleteByJobId(jobId);
        }
        items.forEach(item -> item.setLocinJobId(jobId));
        if (!saveBatch(items)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
    }

    @Override
    public void deleteByJobId(String jobId) {
        if (!delete(Wrappers.<LocinJobTaskItem>lambdaQuery()
                .eq(LocinJobTaskItem::getLocinJobId, jobId))) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    @Override
    public void updateStatus(List<LocinJobTaskItem> tasks, LocinStatusEnum status) {
        for (var task : tasks) {
            task.setLocinStatus(status);
            if (!updateById(task)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
    }
}
