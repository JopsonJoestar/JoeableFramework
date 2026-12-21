package com.joeableframework.ecwms.modules.locin.service;

import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrderItem;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Collection;
import java.util.List;

public interface ILocinOrderItemService extends ICrudService<LocinOrderItem> {

    List<LocinOrderItem> listByOrderIds(Collection<String> orderIds);

    void saveByOrderId(String orderId, List<LocinOrderItem> items, boolean edit);

    void deleteByOrderId(String orderId);
}
