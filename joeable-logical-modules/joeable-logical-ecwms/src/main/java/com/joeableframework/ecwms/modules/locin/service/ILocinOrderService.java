package com.joeableframework.ecwms.modules.locin.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderPageQuery;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrder;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Optional;

public interface ILocinOrderService extends ICrudService<LocinOrder> {

    PageResult<LocinOrder> listPage(LocinOrderPageQuery query);

    String getNextNumber(String warehouseCode, String timeZone);

    Optional<LocinOrder> getByIdForUpdate(String locinOrderId);
}
