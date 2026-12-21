package com.joeableframework.ecwms.modules.locout.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutOrder;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Optional;

public interface ILocoutOrderService extends ICrudService<LocoutOrder> {

    PageResult<LocoutOrder> listPage(LocoutOrderPageQuery query);

    String getNextNumber(String warehouseCode, String timeZone);

    Optional<LocoutOrder> getByIdForUpdate(String locoutOrderId);
}
