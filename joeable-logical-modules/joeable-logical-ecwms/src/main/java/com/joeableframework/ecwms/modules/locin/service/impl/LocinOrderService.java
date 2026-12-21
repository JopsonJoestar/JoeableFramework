package com.joeableframework.ecwms.modules.locin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.common.number.DocumentNumberGenerator;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderPageQuery;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrder;
import com.joeableframework.ecwms.modules.locin.mapper.LocinOrderMapper;
import com.joeableframework.ecwms.modules.locin.service.ILocinOrderService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class LocinOrderService extends CrudService<LocinOrderMapper, LocinOrder> implements ILocinOrderService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<LocinOrder> listPage(LocinOrderPageQuery query) {
        var page = getBaseMapper().selectPageGrid(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    public String getNextNumber(String warehouseCode, String timeZone) {
        return DocumentNumberGenerator.next("IN", warehouseCode, timeZone, getBaseMapper()::selectLastNumber);
    }

    @Override
    public Optional<LocinOrder> getByIdForUpdate(String locinOrderId) {
        return getOneOpt(Wrappers.<LocinOrder>lambdaQuery()
                .eq(LocinOrder::getLocinOrderId, locinOrderId).last("FOR UPDATE"));
    }
}
