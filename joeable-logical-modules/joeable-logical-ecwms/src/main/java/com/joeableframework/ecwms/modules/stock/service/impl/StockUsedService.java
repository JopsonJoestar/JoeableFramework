package com.joeableframework.ecwms.modules.stock.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockRestriction;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockUsed;
import com.joeableframework.ecwms.modules.stock.mapper.StockUsedMapper;
import com.joeableframework.ecwms.modules.stock.service.IStockUsedService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class StockUsedService extends CrudService<StockUsedMapper, StockUsed> implements IStockUsedService {

    @Override
    public List<StockRestriction> listRestrictions(String id) {
        return getBaseMapper().selectRestrictions(id);
    }

    @Override
    public Optional<StockUsed> getByTaskAndStockForUpdate(String taskId, String stockItemId) {
        return getOneOpt(Wrappers.<StockUsed>lambdaQuery()
                .eq(StockUsed::getLocoutJobTaskItemId, taskId).eq(StockUsed::getStockItemId, stockItemId)
                .last("FOR UPDATE"));
    }

    @Override
    public Optional<StockUsed> getByMoveAndStockForUpdate(String moveItemId, String stockItemId) {
        return getOneOpt(Wrappers.<StockUsed>lambdaQuery()
                .eq(StockUsed::getLocnerMoveItemId, moveItemId).eq(StockUsed::getStockItemId, stockItemId)
                .last("FOR UPDATE"));
    }
}
