package com.joeableframework.ecwms.modules.pda.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.WaveStatusEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Vehicle;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IVehicleService;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobPickItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobReviewItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobWave;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutLoad;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutLoadItem;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobPickItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobReviewItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobWaveService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutLoadItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutLoadService;
import com.joeableframework.ecwms.modules.pda.domain.dto.param.PdaPickQuery;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaLocout;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaLocoutLine;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaLocoutRecord;
import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaVehicle;
import com.joeableframework.ecwms.modules.pda.facade.IPdaLocoutFacade;
import com.joeableframework.ecwms.modules.pda.facade.support.PdaLocoutLineAssembler;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PdaLocoutFacade implements IPdaLocoutFacade {

    private final DataAccessScope dataAccessScope;
    private final LocnerCountGuard locnerCountGuard;
    private final ILocoutJobService locoutJobService;
    private final ILocoutJobWaveService locoutJobWaveService;
    private final ILocoutJobPickItemService locoutJobPickItemService;
    private final ILocoutJobReviewItemService locoutJobReviewItemService;
    private final ILocoutLoadItemService locoutLoadItemService;
    private final ILocoutLoadService locoutLoadService;
    private final IVehicleService vehicleService;
    private final ICustomerService customerService;
    private final PdaLocoutLineAssembler pdaLocoutLineAssembler;

    @Override
    public R<PdaLocout> doScanPick(PdaPickQuery query) {
        String warehouseId = query.getWarehouseId();
        if (!query.getWave()) {
            var job = job(warehouseId, query.getNumber());
            if (job.getLocoutJobWaveId() != null) {
                throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "作业已加入波次，请扫描波次号");
            }
            return R.ok(picks(List.of(job), null, false));
        }
        dataAccessScope.requireWarehouse(warehouseId);
        locnerCountGuard.checkRead(warehouseId);
        var wave = locoutJobWaveService.getOneOpt(Wrappers.<LocoutJobWave>lambdaQuery()
                        .eq(LocoutJobWave::getWarehouseId, warehouseId)
                        .eq(LocoutJobWave::getLocoutJobWaveNo, query.getNumber())
                        .notIn(LocoutJobWave::getWaveStatus, WaveStatusEnum.DRAFT, WaveStatusEnum.VOID))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "未找到本仓已审核波次"));
        dataAccessScope.requireVisible(wave.getSysOrgCode(), wave.getCreateId());
        dataAccessScope.requireService(warehouseId, wave.getEntrusterId());
        var jobs = locoutJobService.list(Wrappers.<LocoutJob>lambdaQuery()
                .eq(LocoutJob::getLocoutJobWaveId, wave.getLocoutJobWaveId())
                .orderByAsc(LocoutJob::getWaveOrder, LocoutJob::getLocoutJobId));
        if (jobs.isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "当前波次没有作业");
        }
        for (var member : jobs) {
            dataAccessScope.requireVisible(member.getSysOrgCode(), member.getCreateId());
            if (!warehouseId.equals(member.getWarehouseId()) || !wave.getEntrusterId().equals(member.getEntrusterId())) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "波次成员归属不符");
            }
        }
        return R.ok(picks(jobs, wave, false));
    }

    @Override
    public R<PdaLocout> doScanReview(String warehouseId, String number) {
        var job = job(warehouseId, number);
        if (!Set.of(LocoutStatusEnum.PICKED, LocoutStatusEnum.REVIEWING, LocoutStatusEnum.REVIEWED,
                LocoutStatusEnum.LOADING, LocoutStatusEnum.LOADED).contains(job.getLocoutStatus())) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "请先拣齐整张作业再复核");
        }
        return R.ok(picks(List.of(job), null, true));
    }

    private LocoutJob job(String warehouseId, String number) {
        dataAccessScope.requireWarehouse(warehouseId);
        locnerCountGuard.checkRead(warehouseId);
        var job = locoutJobService.getOneOpt(Wrappers.<LocoutJob>lambdaQuery()
                        .eq(LocoutJob::getWarehouseId, warehouseId).eq(LocoutJob::getLocoutJobNo, number)
                        .notIn(LocoutJob::getLocoutStatus, LocoutStatusEnum.DRAFT, LocoutStatusEnum.VOID))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "未找到本仓已审核出库作业"));
        dataAccessScope.requireVisible(job.getSysOrgCode(), job.getCreateId());
        dataAccessScope.requireService(warehouseId, job.getEntrusterId());
        return job;
    }

    private PdaLocout picks(List<LocoutJob> jobs, LocoutJobWave wave, boolean review) {
        var header = jobs.getFirst();
        var picks = locoutJobPickItemService.list(Wrappers.<LocoutJobPickItem>lambdaQuery()
                        .in(LocoutJobPickItem::getLocoutJobId, jobs.stream().map(LocoutJob::getLocoutJobId).toList())
                        .ne(LocoutJobPickItem::getLocoutStatus, LocoutStatusEnum.VOID)
                        .orderByAsc(LocoutJobPickItem::getLocoutJobPickItemId))
                .stream().collect(Collectors.groupingBy(LocoutJobPickItem::getLocoutJobId));
        var rows = new ArrayList<PdaLocoutLine>();
        var stockIds = new HashMap<String, String>();
        var records = new ArrayList<PdaLocoutRecord>();
        for (var job : jobs) {
            for (var pick : picks.getOrDefault(job.getLocoutJobId(), List.of())) {
                dataAccessScope.requireVisible(pick.getSysOrgCode(), pick.getCreateId());
                var line = new PdaLocoutLine();
                line.setId(pick.getLocoutJobPickItemId());
                line.setVersion(pick.getVersion());
                line.setJobNo(job.getLocoutJobNo());
                line.setQty(review ? pick.getPickQty() : pick.getPlanQty());
                line.setPiece(review ? pick.getPickPiece() : pick.getPlanPiece());
                line.setDoneQty(Objects.requireNonNullElse(review ? pick.getReviewQty() : pick.getPickQty(), BigDecimal.ZERO));
                line.setDonePiece(Objects.requireNonNullElse(review ? pick.getReviewPiece() : pick.getPickPiece(), BigDecimal.ZERO));
                line.setPalletNo(review ? pick.getTargetPalletNo() : pick.getPalletNo());
                line.setExceptionReason(pick.getExceptionReason());
                rows.add(line);
                stockIds.put(line.getId(), review ? pick.getTargetStockItemId() : pick.getStockItemId());
            }
        }
        if (rows.isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "没有有效拣货计划");
        }
        pdaLocoutLineAssembler.fill(rows, stockIds, header.getWarehouseId(), header.getEntrusterId(), wave != null);
        var indexed = rows.stream().collect(Collectors.toMap(PdaLocoutLine::getId, Function.identity()));
        String userId = SecurityUtil.requireLoginUser().getSysUserId();
        if (review) {
            for (var item : reviews(header.getLocoutJobId())) {
                dataAccessScope.requireVisible(item.getSysOrgCode(), item.getCreateId());
                var line = indexed.get(item.getLocoutJobPickItemId());
                records.add(new PdaLocoutRecord(header.getLocoutJobNo(), line.getSkuCode(), item.getReviewMode().getLabel(),
                        item.getReviewQty(), item.getQtyUnit(), item.getReviewTime(), userId.equals(item.getReviewId())));
            }
        } else {
            for (var group : picks.values()) {
                for (var pick : group) {
                    var line = indexed.get(pick.getLocoutJobPickItemId());
                    if (line.getDoneQty().signum() > 0) {
                        records.add(new PdaLocoutRecord(line.getJobNo(), line.getSkuCode(),
                                pick.getWareBinCode() + " → " + pick.getTargetWareBinCode(), line.getDoneQty(),
                                pick.getQtyUnit(), pick.getPickTime(), userId.equals(pick.getPickId())));
                    }
                }
            }
        }
        return document(header, wave, rows, records);
    }

    private List<LocoutJobReviewItem> reviews(String jobId) {
        return locoutJobReviewItemService.list(Wrappers.<LocoutJobReviewItem>lambdaQuery()
                .eq(LocoutJobReviewItem::getLocoutJobId, jobId)
                .ne(LocoutJobReviewItem::getLocoutStatus, LocoutStatusEnum.VOID)
                .orderByDesc(LocoutJobReviewItem::getReviewTime, LocoutJobReviewItem::getLocoutJobReviewItemId));
    }

    @Override
    public R<PdaLocout> doScanLoad(String warehouseId, String number) {
        var job = job(warehouseId, number);
        if (!Set.of(LocoutStatusEnum.REVIEWED, LocoutStatusEnum.LOADING, LocoutStatusEnum.LOADED)
                .contains(job.getLocoutStatus())) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "请先完成整张作业复核");
        }
        var rows = new ArrayList<PdaLocoutLine>();
        var stockIds = new HashMap<String, String>();
        for (var review : reviews(job.getLocoutJobId())) {
            dataAccessScope.requireVisible(review.getSysOrgCode(), review.getCreateId());
            var line = new PdaLocoutLine();
            line.setId(review.getLocoutJobReviewItemId());
            line.setVersion(review.getVersion());
            line.setJobNo(job.getLocoutJobNo());
            line.setPalletNo(review.getPalletNo());
            line.setQty(review.getReviewQty());
            line.setPiece(review.getReviewPiece());
            line.setDoneQty(Objects.requireNonNullElse(review.getLoadQty(), BigDecimal.ZERO));
            line.setDonePiece(Objects.requireNonNullElse(review.getLoadPiece(), BigDecimal.ZERO));
            rows.add(line);
            stockIds.put(line.getId(), review.getStockItemId());
        }
        pdaLocoutLineAssembler.fill(rows, stockIds, warehouseId, job.getEntrusterId(), false);
        var indexed = rows.stream().collect(Collectors.toMap(PdaLocoutLine::getId, Function.identity()));
        var executed = locoutLoadItemService.list(Wrappers.<LocoutLoadItem>lambdaQuery()
                .eq(LocoutLoadItem::getLocoutJobId, job.getLocoutJobId())
                .eq(LocoutLoadItem::getLocoutStatus, LocoutStatusEnum.LOADED));
        var loads = locoutLoadService.listByIds(executed.stream().map(LocoutLoadItem::getLocoutLoadId).distinct().toList())
                .stream().collect(Collectors.toMap(LocoutLoad::getLocoutLoadId, Function.identity()));
        var records = new ArrayList<PdaLocoutRecord>();
        String userId = SecurityUtil.requireLoginUser().getSysUserId();
        for (var item : executed) {
            dataAccessScope.requireVisible(item.getSysOrgCode(), item.getCreateId());
            var line = indexed.get(item.getLocoutJobReviewItemId());
            var load = loads.get(item.getLocoutLoadId());
            dataAccessScope.requireVisible(load.getSysOrgCode(), load.getCreateId());
            records.add(new PdaLocoutRecord(number, line.getSkuCode(), load.getLocoutLoadNo(),
                    item.getLoadQty(), item.getQtyUnit(), load.getLoadTime(), userId.equals(load.getConfirmId())));
        }
        return R.ok(document(job, null, rows, records));
    }

    private PdaLocout document(LocoutJob job, LocoutJobWave wave, List<PdaLocoutLine> rows, List<PdaLocoutRecord> records) {
        var warehouse = dataAccessScope.requireWarehouse(job.getWarehouseId());
        String name = customerService.getOptById(job.getEntrusterId()).map(Customer::getCustomerName).orElse(null);
        if (wave != null) {
            return new PdaLocout(wave.getLocoutJobWaveId(), wave.getLocoutJobWaveNo(), wave.getVersion(),
                    warehouse.getTimeZone(), name, null, null, null, rows, records);
        }
        return new PdaLocout(job.getLocoutJobId(), job.getLocoutJobNo(), job.getVersion(),
                warehouse.getTimeZone(), name, job.getExpressCode(), job.getExpressNo(), job.getExpressSortingCode(), rows, records);
    }

    @Override
    public R<PdaVehicle> doVehicle(String vehicleNo) {
        var vehicle = vehicleService.getOneOpt(Wrappers.<Vehicle>lambdaQuery()
                        .select(Vehicle::getVehicleNo, Vehicle::getDriverName)
                        .eq(Vehicle::getVehicleNo, vehicleNo).eq(Vehicle::getEnabled, true))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "车辆不存在或已停用"));
        return R.ok(new PdaVehicle(vehicle.getVehicleNo(), vehicle.getDriverName()));
    }
}
