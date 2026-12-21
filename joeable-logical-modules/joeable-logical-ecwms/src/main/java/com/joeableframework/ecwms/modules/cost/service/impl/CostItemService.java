package com.joeableframework.ecwms.modules.cost.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostItem;
import com.joeableframework.ecwms.modules.cost.mapper.CostItemMapper;
import com.joeableframework.ecwms.modules.cost.service.ICostItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Service
public class CostItemService extends CrudService<CostItemMapper, CostItem>
        implements ICostItemService {

    @Override
    public List<CostItem> listBillItems(String costId, boolean includeHistory) {
        return list(Wrappers.<CostItem>lambdaQuery().eq(CostItem::getCostId, costId)
                .isNull(!includeHistory, CostItem::getCancelTime)
                .orderByAsc(CostItem::getCreateTime, CostItem::getCostItemId));
    }

    @Override
    public List<CostItem> listLastRevisions(Collection<String> billingKeys) {
        return billingKeys.isEmpty() ? List.of() : getBaseMapper().selectLastRevisions(billingKeys);
    }

    @Override
    public boolean updateCancelled(CostItem item, String operatorId, String reason) {
        return updateFieldsById(item, fields -> fields.set(CostItem::getCancelId, operatorId)
                .set(CostItem::getCancelTime, LocalDateTime.now()).set(CostItem::getCancelReason, reason));
    }
}
