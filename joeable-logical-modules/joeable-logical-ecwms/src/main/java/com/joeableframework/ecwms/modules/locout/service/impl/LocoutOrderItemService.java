package com.joeableframework.ecwms.modules.locout.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocoutOrderStatusEnum;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutOrderItem;
import com.joeableframework.ecwms.modules.locout.mapper.LocoutOrderItemMapper;
import com.joeableframework.ecwms.modules.locout.service.ILocoutOrderItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

@Service
public class LocoutOrderItemService extends CrudService<LocoutOrderItemMapper, LocoutOrderItem> implements ILocoutOrderItemService {

    @Override
    public List<LocoutOrderItem> listByOrderIds(Collection<String> orderIds) {
        if (orderIds.isEmpty()) {
            return List.of();
        }
        return list(Wrappers.<LocoutOrderItem>lambdaQuery()
                .in(LocoutOrderItem::getLocoutOrderId, orderIds).orderByAsc(LocoutOrderItem::getLineNo));
    }

    @Override
    public void saveByOrderId(String orderId, List<LocoutOrderItem> items, boolean edit) {
        if (edit) {
            deleteByOrderId(orderId);
        }
        items.forEach(item -> item.setLocoutOrderId(orderId));
        if (!saveBatch(items)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
    }

    @Override
    public void deleteByOrderId(String orderId) {
        if (!delete(Wrappers.<LocoutOrderItem>lambdaQuery()
                .eq(LocoutOrderItem::getLocoutOrderId, orderId))) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    @Override
    public void updateStatus(String orderId, LocoutOrderStatusEnum status) {
        var items = listByOrderIds(List.of(orderId));
        items.forEach(item -> item.setLocoutStatus(status));
        if (!updateBatchById(items)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }
}
