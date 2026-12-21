package com.joeableframework.ecwms.modules.cost.service;

import com.joeableframework.ecwms.modules.cost.domain.entity.CostItem;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Collection;
import java.util.List;

public interface ICostItemService extends ICrudService<CostItem> {

    List<CostItem> listBillItems(String costId, boolean includeHistory);

    List<CostItem> listLastRevisions(Collection<String> billingKeys);

    boolean updateCancelled(CostItem item, String operatorId, String reason);
}
