package com.joeableframework.ecwms.modules.locner.service;

import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMoveItem;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface ILocnerMoveItemService extends ICrudService<LocnerMoveItem> {

    List<LocnerMoveItem> listByMoveId(String moveId);
}
