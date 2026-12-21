package com.joeableframework.ecwms.modules.locner.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockOriginService;
import com.joeableframework.ecwms.modules.stock.service.StockCapacity;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 按原始库存明细取得货权、来源与数量。前端只传入主键、版本及本次作业量。 */
@Component
@RequiredArgsConstructor
class MoveFrozenStocks {

    private final IStockItemService stockItemService;
    private final IStockOriginService stockOriginService;
    private final ICustomerService customerService;
    private final IWarehouseService warehouseService;
    private final StockCapacity stockCapacity;
    private final BaseAccess access;
    private final CountGuard countGuard;

    @Value
    static class Sources {
        Map<String, StockItem> stocks;
        Map<String, StockOrigin> origins;
        Map<String, String> shippers;
    }

    Map<String, String> warehouses(List<String> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return warehouseService.listByIds(ids).stream()
                .collect(Collectors.toMap(Warehouse::getWarehouseId, Warehouse::getWarehouseName));
    }

    Sources describe(String warehouseId, List<String> ids) {
        var stocks = load(warehouseId, ids, false);
        var origins = stockOriginService.listByIds(stocks.values().stream().map(StockItem::getStockOriginId)
                .collect(Collectors.toSet())).stream().collect(Collectors.toMap(StockOrigin::getStockOriginId, Function.identity()));
        var shippers = customerService.listIdentitiesByIds(stocks.values().stream().map(StockItem::getShipperId)
                .distinct().toList()).stream().collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
        return new Sources(stocks, origins, shippers);
    }

    Warehouse lockWarehouse(String warehouseId) {
        var warehouse = stockCapacity.lockWarehouse(warehouseId);
        countGuard.checkRead(warehouseId);
        return warehouse;
    }

    Map<String, StockItem> load(String warehouseId, List<String> ids, boolean lock) {
        if (ids.isEmpty() || new HashSet<>(ids).size() != ids.size()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "库存明细为空或重复");
        }
        var rows = stockItemService.list(Wrappers.<StockItem>lambdaQuery()
                .eq(StockItem::getWarehouseId, warehouseId).in(StockItem::getStockItemId, ids)
                .orderByAsc(StockItem::getStockItemId).last(lock, "FOR UPDATE"));
        if (rows.size() != ids.size()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "来源库存不属于当前仓库");
        }
        for (StockItem row : rows) {
            access.requireVisible(row.getSysOrgCode(), row.getCreateId());
            if (lock && row.getStockStage() != StockStageEnum.STORED) {
                throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "仅能操作已上架库存");
            }
        }
        if (lock) {
            rows.stream().map(StockItem::getWareBinId).distinct().forEach(bin -> countGuard.checkWrite(warehouseId, bin));
        }
        return rows.stream().collect(Collectors.toMap(StockItem::getStockItemId, Function.identity()));
    }

    static <T> String common(List<T> rows, Function<T, String> getter) {
        String first = getter.apply(rows.getFirst());
        return first != null && rows.stream().allMatch(r -> first.equals(getter.apply(r))) ? first : null;
    }

    /** 只合计同单位且计量完整的明细。 */
    static <T> BigDecimal sum(String unit, List<T> rows, Function<T, BigDecimal> getter) {
        if (unit == null) {
            return null;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (var row : rows) {
            var value = getter.apply(row);
            if (value == null) {
                return null;
            }
            total = total.add(value);
        }
        return total;
    }

    static BigDecimal free(StockItem row) {
        return row.getStockQty().subtract(row.getUsedQty()).subtract(row.getFrozenQty());
    }

    static void checkAmount(BigDecimal qty, BigDecimal available, int precision) {
        if (qty.signum() <= 0 || qty.compareTo(available) > 0 || qty.stripTrailingZeros().scale() > precision) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "数量超出剩余可操作量或计量精度");
        }
    }

    static void version(Long expected, Long current) {
        if (!Objects.equals(expected, current)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    static void saved(boolean success) {
        if (!success) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
    }

    static void updated(boolean success) {
        if (!success) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }
}
