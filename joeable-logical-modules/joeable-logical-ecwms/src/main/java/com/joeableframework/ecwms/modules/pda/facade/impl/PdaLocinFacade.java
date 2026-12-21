package com.joeableframework.ecwms.modules.pda.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.ForceCompleteParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinWorkPageQuery;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.PutawayParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.ReceiveParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.BinScan;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.PendingPutaway;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.TaskScan;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import com.joeableframework.ecwms.modules.locin.facade.ILocinJobActFacade;
import com.joeableframework.ecwms.modules.locin.facade.ILocinJobPutFacade;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobService;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobTaskItemService;
import com.joeableframework.ecwms.modules.pda.convert.PdaLocinConvert;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaJob;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaWarehouse;
import com.joeableframework.ecwms.modules.pda.facade.IPdaLocinFacade;
import com.joeableframework.ecwms.modules.pda.facade.support.PdaLocinJobQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PdaLocinFacade implements IPdaLocinFacade {

    private final DataAccessScope dataAccessScope;
    private final PdaLocinJobQuery pdaLocinJobQuery;
    private final ILocinJobService locinJobService;
    private final ICustomerService customerService;
    private final ILocinJobTaskItemService locinJobTaskItemService;
    private final ILocinJobActFacade locinJobActFacade;
    private final ILocinJobPutFacade locinJobPutFacade;
    private final PdaLocinConvert pdaLocinConvert;

    @Override
    public R<List<PdaWarehouse>> doWarehouses() {
        return R.ok(pdaLocinJobQuery.warehouses().stream().map(pdaLocinConvert::toWarehouse).toList());
    }

    @Override
    public R<PageResult<PdaJob>> doJobs(LocinWorkPageQuery query) {
        dataAccessScope.requireWarehouse(query.getWarehouseId());
        var page = locinJobService.listPending(query);
        return R.ok(new PageResult<>(progress(page.getItems()), page.getTotal()));
    }

    @Override
    public R<PdaJob> doScanJob(String warehouseId, String locinJobNo) {
        dataAccessScope.requireWarehouse(warehouseId);
        var job = pdaLocinJobQuery.scan(warehouseId, locinJobNo);
        dataAccessScope.requireVisible(job.getSysOrgCode(), job.getCreateId());
        dataAccessScope.requireService(job.getWarehouseId(), job.getEntrusterId());
        return R.ok(progress(List.of(job)).getFirst());
    }

    private List<PdaJob> progress(List<LocinJob> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        var names = customerService.listByIds(rows.stream().map(LocinJob::getEntrusterId).distinct().toList()).stream()
                .collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
        var details = locinJobTaskItemService.list(Wrappers.<LocinJobTaskItem>lambdaQuery()
                .in(LocinJobTaskItem::getLocinJobId, rows.stream().map(LocinJob::getLocinJobId).toList()))
                .stream().collect(Collectors.groupingBy(LocinJobTaskItem::getLocinJobId));
        return rows.stream().map(job -> {
            var result = pdaLocinConvert.toJob(job);
            result.setEntrusterName(names.get(job.getEntrusterId()));
            var lines = details.getOrDefault(job.getLocinJobId(), List.of());
            if (!lines.isEmpty() && lines.stream().map(LocinJobTaskItem::getQtyUnit).distinct().count() == 1) {
                result.setQtyUnit(lines.getFirst().getQtyUnit());
                result.setTaskQty(lines.stream().map(LocinJobTaskItem::getTaskQty)
                        .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
                result.setActQty(lines.stream().map(LocinJobTaskItem::getActQty)
                        .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
                result.setPutQty(lines.stream().map(LocinJobTaskItem::getPutQty)
                        .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
            }
            return result;
        }).toList();
    }

    @Override
    public R<List<TaskScan>> doScanSku(String locinJobId, String barcode) {
        return locinJobActFacade.doScanSku(locinJobId, barcode);
    }

    @Override
    public R<List<TaskScan>> doScanPallet(String locinJobId, String palletNo) {
        return locinJobActFacade.doScanPallet(locinJobId, palletNo);
    }

    @Override
    public R<BinScan> doScanBin(String warehouseId, String barcode) {
        return locinJobActFacade.doScanBinByWarehouse(warehouseId, barcode);
    }

    @Override
    public R<String> doReceive(ReceiveParam param) {
        return locinJobActFacade.doReceive(param);
    }

    @Override
    public R<Void> doForceComplete(ForceCompleteParam param) {
        return locinJobActFacade.doForceComplete(param);
    }

    @Override
    public R<List<PendingPutaway>> doPendingPutaway(String locinJobId, String barcode, String palletNo) {
        var pending = locinJobPutFacade.doPendingPutaway(locinJobId, barcode);
        if (palletNo == null) {
            return pending;
        }
        return R.ok(pending.getData().stream().filter(row -> palletNo.equals(row.getPalletNo())
                || palletNo.equals(row.getOriginalPalletNo())).toList());
    }

    @Override
    public R<String> doPutaway(PutawayParam param) {
        return locinJobPutFacade.doPutaway(param);
    }

    @Override
    public R<List<?>> doRecords(String locinJobId, String type) {
        return switch (type) {
            case "RECEIVE" -> R.ok(locinJobActFacade.doRecords(locinJobId).getData());
            case "PUTAWAY" -> R.ok(locinJobPutFacade.doRecords(locinJobId).getData());
            default -> throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择收货或上架记录");
        };
    }
}
