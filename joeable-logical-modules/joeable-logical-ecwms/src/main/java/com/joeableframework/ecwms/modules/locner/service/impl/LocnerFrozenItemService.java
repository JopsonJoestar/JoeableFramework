package com.joeableframework.ecwms.modules.locner.service.impl;

import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerFrozenItem;
import com.joeableframework.ecwms.modules.locner.mapper.LocnerFrozenItemMapper;
import com.joeableframework.ecwms.modules.locner.service.ILocnerFrozenItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class LocnerFrozenItemService extends CrudService<LocnerFrozenItemMapper, LocnerFrozenItem> implements ILocnerFrozenItemService {
}
