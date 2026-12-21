package com.joeableframework.ecwms.modules.locner.facade.support;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockOriginService;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 按原始库存明细取得货权、来源与数量。前端只传入主键、版本及本次作业量。 */
@Component
@RequiredArgsConstructor
public class LocnerStockSource {

    private final IStockItemService stockItemService;
    private final IStockOriginService stockOriginService;
    private final ICustomerService customerService;
    private final StockCapacity stockCapacity;
    private final DataAccessScope dataAccessScope;
    private final LocnerCountGuard locnerCountGuard;

    @Value
    public static class Sources {
        Map<String, StockItem> stocks;
        Map<String, StockOrigin> origins;
        Map<String, String> shippers;
    }

    public Sources describe(String warehouseId, List<String> ids) {
        var stocks = load(warehouseId, ids, false);
        var origins = stockOriginService.listByIds(stocks.values().stream().map(StockItem::getStockOriginId)
                .collect(Collectors.toSet())).stream().collect(Collectors.toMap(StockOrigin::getStockOriginId, Function.identity()));
        var shippers = customerService.listIdentitiesByIds(stocks.values().stream().map(StockItem::getShipperId)
                .distinct().toList()).stream().collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
        return new Sources(stocks, origins, shippers);
    }

    public Warehouse lockWarehouse(String warehouseId) {
        var warehouse = stockCapacity.lockWarehouse(warehouseId);
        locnerCountGuard.checkRead(warehouseId);
        return warehouse;
    }

    public Map<String, StockItem> load(String warehouseId, List<String> ids, boolean lock) {
        if (ids.isEmpty() || new HashSet<>(ids).size() != ids.size()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "库存明细为空或重复");
        }
        var rows = stockItemService.listByWarehouseAndIds(warehouseId, ids, lock);
        if (rows.size() != ids.size()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "来源库存不属于当前仓库");
        }
        for (StockItem row : rows) {
            dataAccessScope.requireVisible(row.getSysOrgCode(), row.getCreateId());
            if (lock && row.getStockStage() != StockStageEnum.STORED) {
                throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "仅能操作已上架库存");
            }
        }
        if (lock) {
            rows.stream().map(StockItem::getWareBinId).distinct().forEach(bin -> locnerCountGuard.checkWrite(warehouseId, bin));
        }
        return rows.stream().collect(Collectors.toMap(StockItem::getStockItemId, Function.identity()));
    }

    public static <T> String common(List<T> rows, Function<T, String> getter) {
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

    public static BigDecimal free(StockItem row) {
        return row.getStockQty().subtract(row.getUsedQty()).subtract(row.getFrozenQty());
    }

    public static void checkAmount(BigDecimal qty, BigDecimal available, int precision) {
        if (qty.signum() <= 0 || qty.compareTo(available) > 0 || qty.stripTrailingZeros().scale() > precision) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "数量超出剩余可操作量或计量精度");
        }
    }
}
