package com.joeableframework.ecwms.modules.locout.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutOrder;
import com.joeableframework.ecwms.modules.locout.mapper.LocoutOrderMapper;
import com.joeableframework.ecwms.modules.locout.service.ILocoutOrderService;
import com.joeableframework.ecwms.modules.stock.service.DocumentNumber;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class LocoutOrderService extends CrudService<LocoutOrderMapper, LocoutOrder> implements ILocoutOrderService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<LocoutOrder> listPage(LocoutOrderPageQuery query) {
        var page = getBaseMapper().selectPageGrid(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    public String getNextNumber(String warehouseCode, String timeZone) {
        return DocumentNumber.next("OUT", warehouseCode, timeZone, getBaseMapper()::selectLastNumber);
    }

    @Override
    public Optional<LocoutOrder> getByIdForUpdate(String locoutOrderId) {
        return getOneOpt(Wrappers.<LocoutOrder>lambdaQuery()
                .eq(LocoutOrder::getLocoutOrderId, locoutOrderId).last("FOR UPDATE"));
    }
}
