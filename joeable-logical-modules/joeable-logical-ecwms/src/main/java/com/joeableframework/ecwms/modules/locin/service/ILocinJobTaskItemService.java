package com.joeableframework.ecwms.modules.locin.service;

import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Collection;
import java.util.List;

public interface ILocinJobTaskItemService extends ICrudService<LocinJobTaskItem> {

    List<LocinJobTaskItem> listByJobIds(Collection<String> jobIds);

    void saveByJobId(String jobId, List<LocinJobTaskItem> items, boolean edit);

    void deleteByJobId(String jobId);

    void updateStatus(List<LocinJobTaskItem> tasks, LocinStatusEnum status);
}
