package com.joeableframework.ecwms.modules.locin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobPlanItem;
import com.joeableframework.ecwms.modules.locin.mapper.LocinJobPlanItemMapper;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobPlanItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class LocinJobPlanItemService extends CrudService<LocinJobPlanItemMapper, LocinJobPlanItem> implements ILocinJobPlanItemService {

    @Override
    public List<LocinJobPlanItem> listByJobId(String locinJobId) {
        return list(Wrappers.<LocinJobPlanItem>lambdaQuery().eq(LocinJobPlanItem::getLocinJobId, locinJobId)
                .orderByAsc(LocinJobPlanItem::getCreateTime, LocinJobPlanItem::getLocinJobPlanItemId));
    }

    @Override
    public List<LocinJobPlanItem> listPendingByBins(Set<String> wareBinIds) {
        if (wareBinIds.isEmpty()) {
            return List.of();
        }
        return list(Wrappers.<LocinJobPlanItem>lambdaQuery()
                .in(LocinJobPlanItem::getWareBinId, wareBinIds)
                .in(LocinJobPlanItem::getLocinStatus, LocinStatusEnum.ASSIGNED, LocinStatusEnum.STORING));
    }
}
