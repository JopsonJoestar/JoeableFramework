package com.joeableframework.ecwms.modules.locout.service;

import com.joeableframework.ecwms.common.enums.LocoutOrderStatusEnum;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutOrderItem;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Collection;
import java.util.List;

public interface ILocoutOrderItemService extends ICrudService<LocoutOrderItem> {

    List<LocoutOrderItem> listByOrderIds(Collection<String> orderIds);

    void saveByOrderId(String orderId, List<LocoutOrderItem> items, boolean edit);

    void deleteByOrderId(String orderId);

    void updateStatus(String orderId, LocoutOrderStatusEnum status);
}
