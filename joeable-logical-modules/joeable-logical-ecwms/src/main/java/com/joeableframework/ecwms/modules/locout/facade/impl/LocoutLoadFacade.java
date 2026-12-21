package com.joeableframework.ecwms.modules.locout.facade.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LoadSelectionEnum;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Vehicle;
import com.joeableframework.ecwms.modules.basedata.service.IVehicleService;
import com.joeableframework.ecwms.modules.locout.convert.ExecutionConvert;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LoadCancelParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LoadConfirmParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LoadLineParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LoadRow;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.ReviewRow;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobReviewItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutLoad;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutLoadItem;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutLoadFacade;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutExecutionMeasure;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutJobGuard;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutJobProgress;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutStockSource;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobReviewItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutLoadItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutLoadService;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import com.joeableframework.ecwms.modules.stock.measure.StockMeasure;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LocoutLoadFacade implements ILocoutLoadFacade {
    private final LocoutJobGuard locoutJobGuard;
    private final LocoutStockSource locoutStockSource;
    private final ExecutionConvert executionConvert;
    private final DataAccessScope dataAccessScope;
    private final ILocoutJobReviewItemService reviewService;
    private final ILocoutLoadService loadService;
    private final ILocoutLoadItemService loadItemService;
    private final IVehicleService vehicleService;
    private final StockLedger stockLedger;
    private final LocoutJobProgress locoutJobProgress;

    @Override
    public PageResult<LoadRow> doPageGrid(ExecutionPageQuery param) {
        locoutJobGuard.readable(param.getWarehouseId());
        return loadService.listLoads(param);
    }

    @Override
    public PageResult<ReviewRow> doListCandidates(ExecutionPageQuery param) {
        locoutJobGuard.readable(param.getWarehouseId());
        return reviewService.listCandidates(param);
    }

    @Override
    public LoadRow doGetById(String warehouseId, String locoutLoadId) {
        locoutJobGuard.readable(warehouseId);
        var header = visible(warehouseId, locoutLoadId);
        var result = executionConvert.toDetail(header);
        result.setItems(loadService.listLoadItems(locoutLoadId));
        return result;
    }

    private LocoutLoad visible(String warehouseId, String id) {
        var header = loadService.getOptById(id).filter(it -> warehouseId.equals(it.getWarehouseId()))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "装车单不存在"));
        dataAccessScope.requireVisible(header.getSysOrgCode(), header.getCreateId());
        return header;
    }

    @Override
    @Transactional
    public String doCreate(LoadConfirmParam param) {
        if (param.getLocoutLoadId() != null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "新增装车单不能指定主键");
        }
        return save(param, false);
    }

    @Override
    @Transactional
    public String doUpdateById(LoadConfirmParam param) {
        if (param.getLocoutLoadId() == null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择装车单");
        }
        return save(param, false);
    }

    @Override
    @Transactional
    public String doConfirm(LoadConfirmParam param) {
        return save(param, true);
    }

    private String save(LoadConfirmParam param, boolean confirm) {
        var warehouse = locoutJobGuard.lock(param.getWarehouseId());
        var key = (confirm ? "LOAD/" : "DRAFT/") + warehouse.getWarehouseId() + "/" + param.getEventKey();
        var hash = stockLedger.hash(param);
        var previous = loadService.getOneOpt(Wrappers.<LocoutLoad>lambdaQuery().eq(LocoutLoad::getEventKey, key));
        if (previous.isPresent()) {
            var load = previous.get();
            dataAccessScope.requireVisible(load.getSysOrgCode(), load.getCreateId());
            if (!hash.equals(load.getRequestHash())) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "装车执行标识重复且内容不同");
            }
            return load.getLocoutLoadId();
        }
        boolean editing = param.getLocoutLoadId() != null;
        var load = editing ? visible(param.getWarehouseId(), param.getLocoutLoadId()) : new LocoutLoad();
        if (editing) {
            requireDraft(load, param.getVersion());
        } else {
            load.setWarehouseId(warehouse.getWarehouseId());
            load.setSysOrgCode(warehouse.getSysOrgCode());
            load.setLocoutLoadNo(loadService.getNextNumber(warehouse.getWarehouseCode(), warehouse.getTimeZone()));
        }
        if (confirm && (StrUtil.isBlank(param.getVehicleNo()) || param.getLoadTime() == null
                || param.getLoadTime().isAfter(LocalDateTime.now(ZoneId.of(warehouse.getTimeZone()))))) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "确认装车必须登记车牌及不晚于当前仓库时间的实际装车时间");
        }
        setVehicle(load, param.getVehicleNo());
        load.setSelectionMode(param.getSelectionMode());
        load.setLoadTime(param.getLoadTime());
        load.setEventKey(key);
        load.setRequestHash(hash);
        load.setLocoutStatus(confirm ? LocoutStatusEnum.LOADED : LocoutStatusEnum.DRAFT);
        load.setRemark(param.getRemark());
        if (confirm) {
            load.setConfirmId(SecurityUtil.requireLoginUser().getSysUserId());
        }
        Map<String, LocoutJob> jobs = new LinkedHashMap<>();
        var lines = resolve(load, param.getItems(), jobs, confirm);
        if (editing) {
            var original = loadItemService.list(Wrappers.<LocoutLoadItem>lambdaQuery()
                    .eq(LocoutLoadItem::getLocoutLoadId, load.getLocoutLoadId()));
            if (confirm) {
                verifyDraft(original, lines);
            }
            for (var old : original) {
                if (!loadItemService.deleteById(old.getLocoutLoadItemId())) {
                    throw new BusinessException(ResultCode.VERSION_CONFLICT);
                }
            }
        }
        if (confirm) {
            total(load, lines);
        }
        if (!(editing ? loadService.updateById(load) : loadService.save(load))) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        for (var line : lines) {
            line.setLocoutLoadId(load.getLocoutLoadId());
            if (!loadItemService.save(line)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
            }
        }
        if (confirm) {
            var event = stockLedger.begin(key, param, load.getWarehouseId(), load.getSysOrgCode(),
                    "w_locout_load", load.getLocoutLoadId(), load.getLocoutLoadNo());
            int n = 0;
            for (var row : lines) {
                var job = jobs.get(row.getLocoutJobId());
                var stock = locoutStockSource.held(job, row.getLocoutJobTaskItemId(), row.getStockItemId(),
                        row.getStockUsedId(), StockStageEnum.REVIEW, row.getLoadQty());
                var amount = new StockMeasure(row.getLoadQty(), row.getLoadPiece(), row.getLoadArea(),
                        row.getLoadVolume(), row.getLoadGrossWeight(), row.getLoadNetWeight());
                stockLedger.load(event, ++n, stock, amount, row.getLocoutJobTaskItemId(), row.getLocoutLoadItemId());
            }
            load.setStockEventId(event.getStockEventId());
            if (!loadService.updateById(load)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
            jobs.keySet().forEach(locoutJobProgress::refresh);
        }
        return load.getLocoutLoadId();
    }

    private void setVehicle(LocoutLoad load, String vehicleNo) {
        Vehicle vehicle = StrUtil.isBlank(vehicleNo) ? null : vehicleService.getEnabledByNoForUpdate(vehicleNo)
                .filter(it -> it.getVehicleNo().equals(vehicleNo))
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择已启用的车辆"));
        load.setVehicleId(vehicle == null ? null : vehicle.getVehicleId());
        load.setVehicleNo(vehicle == null ? null : vehicle.getVehicleNo());
        load.setVehicleType(vehicle == null ? null : vehicle.getVehicleType());
        load.setDriverName(vehicle == null ? null : vehicle.getDriverName());
        load.setDriverPhone(vehicle == null ? null : vehicle.getDriverPhone());
    }

    private List<LocoutLoadItem> resolve(LocoutLoad load, List<LoadLineParam> selected,
                                         Map<String, LocoutJob> jobs, boolean confirm) {
        boolean byJob = load.getSelectionMode() == LoadSelectionEnum.JOB;
        Map<String, LoadLineParam> requests = new LinkedHashMap<>();
        for (var line : selected) {
            if (requests.put(line.getId(), line) != null || byJob == (line.getPiece() != null)) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "选择重复或件数与装车方式不符");
            }
        }
        var rows = reviewService.list(Wrappers.<LocoutJobReviewItem>lambdaQuery()
                .in(byJob, LocoutJobReviewItem::getLocoutJobId, requests.keySet())
                .in(!byJob, LocoutJobReviewItem::getLocoutJobReviewItemId, requests.keySet())
                .in(LocoutJobReviewItem::getLocoutStatus, LocoutStatusEnum.REVIEWED, LocoutStatusEnum.LOADING)
                .orderByAsc(LocoutJobReviewItem::getLocoutJobReviewItemId));
        List<LocoutLoadItem> lines = new ArrayList<>();
        for (var review : rows) {
            dataAccessScope.requireVisible(review.getSysOrgCode(), review.getCreateId());
            var job = jobs.computeIfAbsent(review.getLocoutJobId(), id -> locoutJobGuard.job(load.getWarehouseId(), id));
            if (job.getLocoutStatus() != LocoutStatusEnum.REVIEWED && job.getLocoutStatus() != LocoutStatusEnum.LOADING) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅允许已复核或部分装车的作业");
            }
            var request = requests.get(byJob ? job.getLocoutJobId() : review.getLocoutJobReviewItemId());
            LocoutJobGuard.requireVersion(request.getVersion(), byJob ? job.getVersion() : review.getVersion());
            var remaining = LocoutExecutionMeasure.review(review).subtract(LocoutExecutionMeasure.load(review));
            if (remaining.getQty().signum() <= 0) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "可装车数量已经变化");
            }
            var part = byJob ? remaining : byPiece(remaining, request.getPiece(), locoutStockSource.precision(review.getQtyUnit()));
            var line = executionConvert.toEntity(review);
            line.setLocoutStatus(load.getLocoutStatus());
            line.setPlannedPiece(part.getPiece());
            line.setPlannedQty(part.getQty());
            if (confirm) {
                LocoutExecutionMeasure.load(line, part);
            }
            lines.add(line);
        }
        if (requests.size() != (byJob ? jobs.size() : rows.size())) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "待装作业或复核明细已经变化，请重新挑选");
        }
        var sample = jobs.values().iterator().next();
        boolean same = jobs.values().stream().allMatch(job -> Objects.equals(sample.getCarrierId(), job.getCarrierId()));
        load.setCarrierId(same ? sample.getCarrierId() : null);
        load.setCarrierContactName(same ? sample.getCarrierContactName() : null);
        load.setCarrierContactPhone(same ? sample.getCarrierContactPhone() : null);
        return lines;
    }

    static StockMeasure byPiece(StockMeasure remaining, BigDecimal piece, int precision) {
        if (remaining.getPiece() == null || piece.signum() <= 0 || piece.compareTo(remaining.getPiece()) > 0) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "件数超过剩余量或缺少件数计量");
        }
        if (piece.compareTo(remaining.getPiece()) == 0) {
            return remaining;
        }
        var inverted = new StockMeasure(remaining.getPiece(), remaining.getQty(), remaining.getArea(),
                remaining.getVolume(), remaining.getGross(), remaining.getNet()).take(piece);
        var qty = inverted.getPiece();
        if (qty.signum() <= 0 || qty.compareTo(remaining.getQty()) >= 0 || qty.stripTrailingZeros().scale() > precision) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "件数折算后的主数量无效或超过主单位精度");
        }
        return new StockMeasure(qty, piece, inverted.getArea(), inverted.getVolume(), inverted.getGross(), inverted.getNet());
    }

    private static void verifyDraft(List<LocoutLoadItem> old, List<LocoutLoadItem> current) {
        var byReview = old.stream().collect(Collectors.toMap(LocoutLoadItem::getLocoutJobReviewItemId, Function.identity()));
        if (old.size() != current.size() || current.stream().anyMatch(row -> {
            var prior = byReview.get(row.getLocoutJobReviewItemId());
            return prior == null || prior.getPlannedQty().compareTo(row.getPlannedQty()) != 0
                    || Objects.compare(prior.getPlannedPiece(), row.getPlannedPiece(),
                            Comparator.nullsFirst(BigDecimal::compareTo)) != 0;
        })) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "装车明细或待装数量已变化，请重新暂存后确认");
        }
    }

    private static BigDecimal sum(List<LocoutLoadItem> rows, Function<LocoutLoadItem, BigDecimal> field) {
        return rows.stream().anyMatch(it -> field.apply(it) == null) ? null
                : rows.stream().map(field).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static void total(LocoutLoad load, List<LocoutLoadItem> lines) {
        var first = lines.getFirst();
        if (lines.stream().map(LocoutLoadItem::getQtyUnit).distinct().count() == 1) {
            load.setQtyUnit(first.getQtyUnit());
            load.setTotalQty(sum(lines, LocoutLoadItem::getLoadQty));
        }
        if (lines.stream().map(LocoutLoadItem::getPieceUnit).distinct().count() == 1) {
            load.setPieceUnit(first.getPieceUnit());
            load.setTotalPiece(sum(lines, LocoutLoadItem::getLoadPiece));
        }
        if (lines.stream().map(LocoutLoadItem::getWeightUnit).distinct().count() == 1) {
            load.setWeightUnit(first.getWeightUnit());
            load.setTotalGrossWeight(sum(lines, LocoutLoadItem::getLoadGrossWeight));
            load.setTotalNetWeight(sum(lines, LocoutLoadItem::getLoadNetWeight));
        }
        if (lines.stream().map(LocoutLoadItem::getVolumeUnit).distinct().count() == 1) {
            load.setVolumeUnit(first.getVolumeUnit());
            load.setTotalVolume(sum(lines, LocoutLoadItem::getLoadVolume));
        }
        load.setPalletQty(BigDecimal.valueOf(lines.stream().map(LocoutLoadItem::getPalletNo)
                .filter(StrUtil::isNotBlank).distinct().count()));
    }

    private static void requireDraft(LocoutLoad row, Long version) {
        LocoutJobGuard.requireVersion(version, row.getVersion());
        if (row.getLocoutStatus() != LocoutStatusEnum.DRAFT) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "装车单已处理");
        }
    }

    @Override
    @Transactional
    public void doCancel(LoadCancelParam param) {
        locoutJobGuard.lock(param.getWarehouseId());
        var header = visible(param.getWarehouseId(), param.getLocoutLoadId());
        requireDraft(header, param.getVersion());
        var rows = loadItemService.list(Wrappers.<LocoutLoadItem>lambdaQuery()
                .eq(LocoutLoadItem::getLocoutLoadId, header.getLocoutLoadId()));
        for (var row : rows) {
            row.setLocoutStatus(LocoutStatusEnum.VOID);
            if (!loadItemService.updateById(row)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
        header.setLocoutStatus(LocoutStatusEnum.VOID);
        if (!loadService.updateById(header)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }
}
