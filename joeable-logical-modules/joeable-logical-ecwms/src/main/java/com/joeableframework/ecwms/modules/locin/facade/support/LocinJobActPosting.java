package com.joeableframework.ecwms.modules.locin.facade.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.ExpiryTypeEnum;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.common.enums.WareZoneModeEnum;
import com.joeableframework.ecwms.common.enums.WareZoneTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.catalog.StandardDataValidator;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareZone;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.ISkuService;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.basedata.service.IWareZoneService;
import com.joeableframework.ecwms.modules.locin.convert.ReceiptConvert;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.ReceiveItemParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.ReceiveParam;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobActItem;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobActItemService;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockOriginService;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 一次确认按任务及收货属性创建来源，品质只拆库存行。由调用方在锁定仓库、订单和作业后使用。 */
@Component
@RequiredArgsConstructor
public class LocinJobActPosting {

    private final DataAccessScope dataAccessScope;
    private final StandardDataValidator standardDataValidator;
    private final LocinJobGuard locinJobGuard;
    private final IWareZoneService wareZoneService;
    private final IWareBinService wareBinService;
    private final ISkuService skuService;
    private final ILocinJobActItemService locinJobActItemService;
    private final IStockItemService stockItemService;
    private final IStockOriginService stockOriginService;
    private final ReceiptConvert receiptConvert;
    private final LocinJobActMeasure locinJobActMeasure;
    private final StockLedger stockLedger;

    @Value
    private static class Source {
        String taskId;
        String palletNo;
        String batchNo;
        LocalDate productionDate;
        LocalDate expiryDate;
        String countryCode;
    }

    public void post(LocinJob job, ReceiveParam param, Map<String, LocinJobTaskItem> tasks, StockEvent event) {
        var warehouse = dataAccessScope.requireWarehouse(job.getWarehouseId());
        var bin = receivingBin(job, param.getWareBinId());
        var grouped = new LinkedHashMap<Source, List<ReceiveItemParam>>();
        for (var item : param.getItems()) {
            var task = tasks.get(item.getLocinJobTaskItemId());
            if (task == null || Boolean.TRUE.equals(task.getForced()) || task.getActQty() != null
                    && task.getActQty().compareTo(task.getTaskQty()) >= 0) {
                throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "收货任务无效或已经收完");
            }
            var source = new Source(task.getLocinJobTaskItemId(), item.getPalletNo(), item.getBatchNo(),
                    item.getProductionDate(), item.getExpiryDate(), item.getCountryCode());
            grouped.computeIfAbsent(source, unused -> new ArrayList<>()).add(item);
        }
        var pallets = grouped.keySet().stream().map(Source::getPalletNo).filter(Objects::nonNull).distinct().toList();
        if (!pallets.isEmpty() && stockItemService.exists(Wrappers.<StockItem>lambdaQuery()
                .eq(StockItem::getWarehouseId, job.getWarehouseId()).gt(StockItem::getStockQty, BigDecimal.ZERO)
                .in(StockItem::getPalletNo, pallets).ne(StockItem::getWareBinId, bin.getWareBinId()))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "实物托盘已在其他库位");
        }
        var products = skuService.listByIds(tasks.values().stream().map(LocinJobTaskItem::getSkuId).distinct().toList())
                .stream().collect(Collectors.toMap(Sku::getSkuId, Function.identity()));
        int lineNo = 0;
        for (var group : grouped.entrySet()) {
            var source = group.getKey();
            var task = tasks.get(source.getTaskId());
            var sku = products.get(task.getSkuId());
            locinJobGuard.requireOwner(job, task.getShipperId());
            if (sku == null || !Boolean.TRUE.equals(sku.getEnabled()) || !sku.getEntrusterId().equals(job.getEntrusterId())
                    || !task.getEntrusterId().equals(job.getEntrusterId()) || !task.getQtyUnit().equals(sku.getQtyUnit())) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "商品、委托人或主单位已失效");
            }
            var act = registration(task, source, event, bin, sku, warehouse);
            var rows = new LinkedHashMap<QcStatusEnum, StockItem>();
            var precision = standardDataValidator.unit(task.getQtyUnit()).getDecimalPlaces();
            for (var line : group.getValue()) {
                locinJobActMeasure.calculate(task, sku, line, precision);
                var row = rows.computeIfAbsent(line.getQcStatus(), quality -> {
                    var balance = new StockItem();
                    balance.setQcStatus(quality);
                    return balance;
                });
                LocinJobActMeasure.accumulate(act, task, row, line);
            }
            if (rows.size() == 1) {
                act.setQcStatus(rows.keySet().iterator().next());
            }
            if (task.getPrice() != null) {
                act.setTotalAmount(act.getActQty().multiply(task.getPrice()).setScale(6, RoundingMode.HALF_UP));
            }
            if (!locinJobActItemService.save(act)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
            }
            var origin = origin(warehouse, act, task, sku, job, event);
            for (var item : rows.values()) {
                receiptConvert.fillBalance(origin, item);
                item.setStockStage(StockStageEnum.RECEIVING);
                item.setWareZoneId(bin.getWareZoneId());
                item.setWareBinId(bin.getWareBinId());
                if (item.getQcStatus() == QcStatusEnum.NORMAL || rows.size() == 1) {
                    item.setPalletNo(act.getPalletNo());
                }
                stockLedger.receive(event, ++lineNo, item, act.getLocinJobActItemId());
            }
        }
    }

    private WareBin receivingBin(LocinJob job, String binId) {
        var bin = wareBinService.getOptById(binId).filter(b -> Boolean.TRUE.equals(b.getEnabled())
                && job.getWarehouseId().equals(b.getWarehouseId()))
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE, "请选择当前仓库的有效收货库位"));
        var mode = Boolean.TRUE.equals(job.getBonded()) ? WareZoneModeEnum.BONDED : WareZoneModeEnum.GENERAL;
        if (!wareZoneService.exists(Wrappers.<WareZone>lambdaQuery()
                .eq(WareZone::getWarehouseId, job.getWarehouseId()).eq(WareZone::getWareZoneId, bin.getWareZoneId())
                .eq(WareZone::getEnabled, true).eq(WareZone::getWareZoneType, WareZoneTypeEnum.RECEIVING)
                .eq(WareZone::getWareZoneMode, mode))) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "收货区停用或监管属性不匹配");
        }
        return bin;
    }

    private LocinJobActItem registration(LocinJobTaskItem task, Source source, StockEvent event,
                                         WareBin bin, Sku sku, Warehouse warehouse) {
        var act = receiptConvert.toAct(task);
        act.setPalletNo(source.getPalletNo());
        if (source.getBatchNo() != null) {
            act.setBatchNo(source.getBatchNo());
        }
        if (source.getCountryCode() != null) {
            standardDataValidator.requireCountry(source.getCountryCode());
            act.setCountryCode(source.getCountryCode());
        }
        if (source.getProductionDate() != null) {
            act.setProductionDate(source.getProductionDate());
        }
        if (source.getExpiryDate() != null) {
            act.setExpiryDate(source.getExpiryDate());
        }
        if (act.getExpiryDate() == null && sku.getExpiryDays() != null && sku.getExpiryType() != null) {
            LocalDate start = sku.getExpiryType() == ExpiryTypeEnum.PRODUCTION ? act.getProductionDate()
                    : event.getEventTime().atZone(ZoneId.systemDefault()).withZoneSameInstant(
                            ZoneId.of(warehouse.getTimeZone())).toLocalDate();
            if (start != null) {
                act.setExpiryDate(start.plusDays(sku.getExpiryDays()));
            }
        }
        if (act.getProductionDate() != null && act.getExpiryDate() != null
                && act.getExpiryDate().isBefore(act.getProductionDate())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "到期日期不得早于生产日期");
        }
        act.setLocinStatus(LocinStatusEnum.RECEIVED);
        act.setReceiverId(event.getOperatorId());
        act.setReceiveTime(event.getEventTime());
        act.setQcId(event.getOperatorId());
        act.setQcTime(event.getEventTime());
        act.setWareBinId(bin.getWareBinId());
        act.setWareBinCode(bin.getWareBinCode());
        act.setAreaUnit(sku.getAreaUnit());
        act.setPlanQty(BigDecimal.ZERO);
        act.setPutQty(BigDecimal.ZERO);
        return act;
    }

    private StockOrigin origin(Warehouse warehouse, LocinJobActItem act, LocinJobTaskItem task, Sku sku,
                               LocinJob job, StockEvent event) {
        var origin = receiptConvert.toOrigin(act);
        receiptConvert.fillProduct(task, origin);
        receiptConvert.fillMeasures(sku, origin);
        origin.setWarehouseId(warehouse.getWarehouseId());
        origin.setBonded(job.getBonded());
        origin.setRecordCode(warehouse.getRecordCode());
        origin.setCustomsEmsNo(warehouse.getCustomsEmsNo());
        origin.setCreateId(event.getOperatorId());
        origin.setCreateTime(event.getEventTime());
        if (!stockOriginService.save(origin)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        return origin;
    }
}
