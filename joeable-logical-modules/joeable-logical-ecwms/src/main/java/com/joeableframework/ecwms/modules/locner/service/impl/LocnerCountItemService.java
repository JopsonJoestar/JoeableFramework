package com.joeableframework.ecwms.modules.locner.service.impl;

import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCountItem;
import com.joeableframework.ecwms.modules.locner.mapper.LocnerCountItemMapper;
import com.joeableframework.ecwms.modules.locner.service.ILocnerCountItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class LocnerCountItemService extends CrudService<LocnerCountItemMapper, LocnerCountItem> implements ILocnerCountItemService {
}
