package com.joeableframework.ecwms.modules.locout.service.impl;

import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutLoadItem;
import com.joeableframework.ecwms.modules.locout.mapper.LocoutLoadItemMapper;
import com.joeableframework.ecwms.modules.locout.service.ILocoutLoadItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class LocoutLoadItemService extends CrudService<LocoutLoadItemMapper, LocoutLoadItem> implements ILocoutLoadItemService {
}
