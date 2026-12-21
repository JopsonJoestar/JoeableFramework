package com.joeableframework.ecwms.modules.locin.service.impl;

import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobActItem;
import com.joeableframework.ecwms.modules.locin.mapper.LocinJobActItemMapper;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobActItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class LocinJobActItemService extends CrudService<LocinJobActItemMapper, LocinJobActItem> implements ILocinJobActItemService {
}
