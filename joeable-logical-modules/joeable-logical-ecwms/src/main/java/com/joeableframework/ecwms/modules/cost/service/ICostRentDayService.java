package com.joeableframework.ecwms.modules.cost.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.RentPageQuery;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.RentRow;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRentDay;
import com.joeableframework.ecwms.modules.cost.engine.CostPeriod;
import com.joeableframework.ecwms.modules.stock.service.IStockAppendService;

import java.time.LocalDate;
import java.util.List;

public interface ICostRentDayService extends IStockAppendService<CostRentDay> {

    PageResult<RentRow> listPage(RentPageQuery query, CostPeriod period);

    List<RentRow> listLatest(List<CostRentDay> days);

    LocalDate getLastDate(String costContractId);
}
