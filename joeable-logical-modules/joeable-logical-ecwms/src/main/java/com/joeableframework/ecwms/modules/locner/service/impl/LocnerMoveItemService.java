package com.joeableframework.ecwms.modules.locner.service.impl;

import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMoveItem;
import com.joeableframework.ecwms.modules.locner.mapper.LocnerMoveItemMapper;
import com.joeableframework.ecwms.modules.locner.service.ILocnerMoveItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class LocnerMoveItemService extends CrudService<LocnerMoveItemMapper, LocnerMoveItem> implements ILocnerMoveItemService {
}
