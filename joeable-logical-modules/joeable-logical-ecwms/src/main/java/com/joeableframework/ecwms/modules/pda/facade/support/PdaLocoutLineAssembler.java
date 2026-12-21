package com.joeableframework.ecwms.modules.pda.facade.support;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuPackService;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.locout.domain.LocoutPickGroupKey;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaLocoutLine;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaPack;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockOriginService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 按单据批量补齐扫码所需的库存来源、包装和库位。客户端只收到所选步骤的业务量。 */
@Component
@RequiredArgsConstructor
public class PdaLocoutLineAssembler {

    private final DataAccessScope dataAccessScope;
    private final IStockItemService stockItemService;
    private final IStockOriginService stockOriginService;
    private final IWareBinService wareBinService;
    private final ICustomerService customerService;
    private final ISkuPackService skuPackService;

    public void fill(List<PdaLocoutLine> rows, Map<String, String> stockIds, String warehouseId,
                     String entrusterId, boolean wave) {
        var stocks = stockItemService.listByIds(stockIds.values().stream().distinct().toList()).stream()
                .collect(Collectors.toMap(StockItem::getStockItemId, Function.identity()));
        for (var stock : stocks.values()) {
            if (!warehouseId.equals(stock.getWarehouseId()) || !entrusterId.equals(stock.getEntrusterId())) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "库存明细与出库作业不匹配");
            }
            dataAccessScope.requireVisible(stock.getSysOrgCode(), stock.getCreateId());
        }
        var origins = stockOriginService.listByIds(stocks.values().stream().map(StockItem::getStockOriginId).distinct().toList())
                .stream().collect(Collectors.toMap(StockOrigin::getStockOriginId, Function.identity()));
        var bins = wareBinService.listByIds(stocks.values().stream().map(StockItem::getWareBinId).distinct().toList())
                .stream().collect(Collectors.toMap(WareBin::getWareBinId, Function.identity()));
        var names = customerService.listByIds(stocks.values().stream().map(StockItem::getShipperId).distinct().toList())
                .stream().collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
        var packages = skuPackService.listPacks(stocks.values().stream().map(StockItem::getSkuId).distinct().toList())
                .stream().filter(pack -> pack.getBarcode() != null)
                .collect(Collectors.groupingBy(PdaPack::getSkuId));
        var groups = new HashMap<LocoutPickGroupKey, Integer>();
        var order = new HashMap<String, Integer>();
        for (var line : rows) {
            var item = stocks.get(stockIds.get(line.getId()));
            if (item == null) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "未找到作业引用的库存明细");
            }
            var origin = origins.get(item.getStockOriginId());
            var bin = bins.get(item.getWareBinId());
            if (origin == null || !warehouseId.equals(origin.getWarehouseId()) || !entrusterId.equals(origin.getEntrusterId())
                    || bin == null || !warehouseId.equals(bin.getWarehouseId())) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "作业引用的库存来源或库位不正确");
            }
            dataAccessScope.requireVisible(origin.getSysOrgCode(), origin.getCreateId());
            dataAccessScope.requireVisible(bin.getSysOrgCode(), bin.getCreateId());
            line.setSkuCode(origin.getSkuCode());
            line.setSkuName(origin.getSkuName());
            line.setShipperName(names.get(item.getShipperId()));
            line.setBatchNo(origin.getBatchNo());
            line.setProductionDate(origin.getProductionDate());
            line.setExpiryDate(origin.getExpiryDate());
            line.setBinCode(bin.getWareBinCode());
            line.setBinBarcode(bin.getWareBinBarcode());
            line.setQtyUnit(item.getQtyUnit());
            line.setPieceUnit(item.getPieceUnit());
            line.setPacks(packages.getOrDefault(item.getSkuId(), List.of()).stream()
                    .filter(pack -> Objects.equals(pack.getPackId(), origin.getPackId())).toList());
            if (wave) {
                line.setGroupNo(groups.computeIfAbsent(LocoutPickGroupKey.of(item, origin), ignored -> groups.size() + 1));
            }
            order.put(bin.getWareBinCode(), bin.getPickOrder());
        }
        // 同一库位保持上游给出的波次成员与拣货计划顺序。
        rows.sort(Comparator.comparing((PdaLocoutLine line) -> order.get(line.getBinCode()),
                Comparator.nullsLast(Integer::compareTo)).thenComparing(PdaLocoutLine::getBinCode));
    }
}
