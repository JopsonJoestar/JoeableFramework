package com.joeableframework.ecwms.modules.cost.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.RentPageQuery;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.RentRow;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRentDay;
import com.joeableframework.ecwms.modules.cost.engine.CostPeriod;
import com.joeableframework.ecwms.modules.cost.mapper.CostRentDayMapper;
import com.joeableframework.ecwms.modules.cost.service.ICostRentDayService;
import com.joeableframework.ecwms.modules.stock.service.impl.StockAppendService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class CostRentDayService extends StockAppendService<CostRentDayMapper, CostRentDay>
        implements ICostRentDayService {

    @Override
    public PageResult<RentRow> listPage(RentPageQuery query, CostPeriod period) {
        var page = getBaseMapper().selectDays(Page.of(query.getPage(), query.getPageSize()), query.getCostContractId(),
                period.start(), period.end(), Boolean.TRUE.equals(query.getHistory()));
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    public List<RentRow> listLatest(List<CostRentDay> days) {
        if (days.isEmpty()) {
            return List.of();
        }
        var links = days.stream().map(CostRentDay::getCostContractRateId).distinct().toList();
        var start = days.stream().map(CostRentDay::getRentDate).min(LocalDate::compareTo).orElseThrow();
        var end = days.stream().map(CostRentDay::getRentDate).max(LocalDate::compareTo).orElseThrow();
        return getBaseMapper().selectLatest(links, start, end);
    }

    @Override
    public LocalDate getLastDate(String costContractId) {
        return getBaseMapper().selectLastDate(costContractId);
    }
}
