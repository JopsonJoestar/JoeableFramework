package com.joeableframework.ecwms.modules.locner.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMoveItem;
import com.joeableframework.ecwms.modules.locner.mapper.LocnerMoveItemMapper;
import com.joeableframework.ecwms.modules.locner.service.ILocnerMoveItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LocnerMoveItemService extends CrudService<LocnerMoveItemMapper, LocnerMoveItem> implements ILocnerMoveItemService {

    @Override
    public List<LocnerMoveItem> listByMoveId(String moveId) {
        return list(Wrappers.<LocnerMoveItem>lambdaQuery()
                .eq(LocnerMoveItem::getLocnerMoveId, moveId)
                .orderByAsc(LocnerMoveItem::getCreateTime, LocnerMoveItem::getLocnerMoveItemId));
    }
}
