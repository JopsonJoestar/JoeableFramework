package com.joeableframework.ecwms.modules.locin.service.impl;

import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import com.joeableframework.ecwms.modules.locin.mapper.LocinJobTaskItemMapper;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobTaskItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class LocinJobTaskItemService extends CrudService<LocinJobTaskItemMapper, LocinJobTaskItem> implements ILocinJobTaskItemService {
}
