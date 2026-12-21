package com.joeableframework.ecwms.modules.locin.service;

import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobPlanItem;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;
import java.util.Set;

public interface ILocinJobPlanItemService extends ICrudService<LocinJobPlanItem> {

    List<LocinJobPlanItem> listByJobId(String locinJobId);

    List<LocinJobPlanItem> listPendingByBins(Set<String> wareBinIds);
}
