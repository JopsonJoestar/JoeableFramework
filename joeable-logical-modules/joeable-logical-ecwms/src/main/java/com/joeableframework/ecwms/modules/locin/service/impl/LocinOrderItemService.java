package com.joeableframework.ecwms.modules.locin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrderItem;
import com.joeableframework.ecwms.modules.locin.mapper.LocinOrderItemMapper;
import com.joeableframework.ecwms.modules.locin.service.ILocinOrderItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

@Service
public class LocinOrderItemService extends CrudService<LocinOrderItemMapper, LocinOrderItem> implements ILocinOrderItemService {

    @Override
    public List<LocinOrderItem> listByOrderIds(Collection<String> orderIds) {
        if (orderIds.isEmpty()) {
            return List.of();
        }
        return list(Wrappers.<LocinOrderItem>lambdaQuery()
                .in(LocinOrderItem::getLocinOrderId, orderIds).orderByAsc(LocinOrderItem::getLineNo));
    }

    @Override
    public void saveByOrderId(String orderId, List<LocinOrderItem> items, boolean edit) {
        if (edit) {
            deleteByOrderId(orderId);
        }
        items.forEach(item -> item.setLocinOrderId(orderId));
        if (!saveBatch(items)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
    }

    @Override
    public void deleteByOrderId(String orderId) {
        if (!delete(Wrappers.<LocinOrderItem>lambdaQuery()
                .eq(LocinOrderItem::getLocinOrderId, orderId))) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }
}
