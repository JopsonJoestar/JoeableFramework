package com.joeableframework.ecwms.modules.locout.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobTaskPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Collection;
import java.util.List;

public interface ILocoutJobTaskItemService extends ICrudService<LocoutJobTaskItem> {

    PageResult<LocoutJobTaskItem> listPage(LocoutJobTaskPageQuery query);

    List<LocoutJobTaskItem> listByJobIds(Collection<String> jobIds);

    void saveByJobId(String jobId, List<LocoutJobTaskItem> items, boolean edit);

    void deleteByJobId(String jobId);

    void updateStatus(List<LocoutJobTaskItem> tasks, LocoutStatusEnum status);
}
