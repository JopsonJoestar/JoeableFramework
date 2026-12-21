package com.joeableframework.ecwms.modules.locin.facade.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobActItem;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobPlanItem;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobActItemService;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobPlanItemService;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.ecwms.modules.stock.measure.StockMeasure;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockOriginService;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 只从授权作业的登记行回查收货库存，不接受客户端指定的货主或来源。 */
@Component
@RequiredArgsConstructor
public class LocinJobPutSourceLoader {

    private final ILocinJobActItemService locinJobActItemService;
    private final ILocinJobPlanItemService locinJobPlanItemService;
    private final IStockItemService stockItemService;
    private final IStockOriginService stockOriginService;
    private final ICustomerService customerService;

    @Value
    public static class Context {
        LocinJob job;
        Map<String, LocinJobActItem> acts;
        Map<String, StockOrigin> origins;
        Map<String, StockItem> sources;
        List<LocinJobPlanItem> plans;

        public StockItem requireSource(String id) {
            StockItem stock = sources.get(id);
            if (stock == null || stock.getStockQty().signum() <= 0 || stock.getFrozenQty().signum() != 0
                    || stock.getUsedQty().signum() != 0 || act(stock).getLocinStatus() == LocinStatusEnum.VOID) {
                throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "请选择当前作业的有效待上架库存");
            }
            return stock;
        }

        public LocinJobActItem act(StockItem source) {
            return acts.get(origins.get(source.getStockOriginId()).getLocinJobActItemId());
        }

        public List<LocinJobPlanItem> activePlans(StockItem source) {
            return plans.stream().filter(p -> p.getSourceStockItemId().equals(source.getStockItemId()))
                    .filter(p -> p.getLocinStatus() == LocinStatusEnum.ASSIGNED || p.getLocinStatus() == LocinStatusEnum.STORING)
                    .toList();
        }

        public StockMeasure unplanned(StockItem source) {
            StockMeasure result = StockMeasure.remaining(source);
            for (var plan : activePlans(source)) {
                result = result.subtract(StockMeasure.outstanding(plan));
            }
            return result;
        }
    }

    public Context load(LocinJob job) {
        var byAct = locinJobActItemService.list(Wrappers.<LocinJobActItem>lambdaQuery()
                        .eq(LocinJobActItem::getLocinJobId, job.getLocinJobId())).stream()
                .collect(Collectors.toMap(LocinJobActItem::getLocinJobActItemId, Function.identity()));
        if (byAct.isEmpty()) {
            return new Context(job, byAct, Map.of(), Map.of(), List.of());
        }
        var byOrigin = stockOriginService.list(Wrappers.<StockOrigin>lambdaQuery()
                        .eq(StockOrigin::getWarehouseId, job.getWarehouseId())
                        .eq(StockOrigin::getEntrusterId, job.getEntrusterId())
                        .in(StockOrigin::getLocinJobActItemId, byAct.keySet())).stream()
                .collect(Collectors.toMap(StockOrigin::getStockOriginId, Function.identity()));
        if (byOrigin.isEmpty()) {
            return new Context(job, byAct, byOrigin, Map.of(), List.of());
        }
        var sources = stockItemService.list(Wrappers.<StockItem>lambdaQuery()
                        .eq(StockItem::getWarehouseId, job.getWarehouseId())
                        .eq(StockItem::getEntrusterId, job.getEntrusterId())
                        .eq(StockItem::getStockStage, StockStageEnum.RECEIVING)
                        .in(StockItem::getStockOriginId, byOrigin.keySet())).stream()
                .collect(Collectors.toMap(StockItem::getStockItemId, Function.identity()));
        return new Context(job, byAct, byOrigin, sources, locinJobPlanItemService.listByJobId(job.getLocinJobId()));
    }

    public Map<String, String> shipperNames(Context context) {
        var ids = context.getSources().values().stream().map(StockItem::getShipperId).collect(Collectors.toSet());
        return customerService.listByIds(ids).stream()
                .collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
    }
}
