package com.joeableframework.ecwms.modules.locin.service.impl;

import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrderItem;
import com.joeableframework.ecwms.modules.locin.mapper.LocinOrderItemMapper;
import com.joeableframework.ecwms.modules.locin.service.ILocinOrderItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class LocinOrderItemService extends CrudService<LocinOrderItemMapper, LocinOrderItem> implements ILocinOrderItemService {
}
