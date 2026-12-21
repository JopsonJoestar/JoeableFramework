package com.joeableframework.ecwms.modules.locout.service.impl;

import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutOrderItem;
import com.joeableframework.ecwms.modules.locout.mapper.LocoutOrderItemMapper;
import com.joeableframework.ecwms.modules.locout.service.ILocoutOrderItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class LocoutOrderItemService extends CrudService<LocoutOrderItemMapper, LocoutOrderItem> implements ILocoutOrderItemService {
}
