package com.joeableframework.ecwms.modules.locout.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.common.enums.ReviewModeEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.locout.convert.ExecutionConvert;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ExecutionPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ReviewAutoParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ReviewCancelParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.ReviewConfirmParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.ReviewDetail;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.ReviewRow;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobPickItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobReviewItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutLoadItem;
import com.joeableframework.ecwms.modules.locout.facade.ILocoutReviewFacade;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutExecutionMeasure;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutJobGuard;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutJobProgress;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutStockSource;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobPickItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobReviewItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutLoadItemService;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import com.joeableframework.ecwms.modules.stock.measure.StockMeasure;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class LocoutReviewFacade implements ILocoutReviewFacade {
    private final LocoutJobGuard locoutJobGuard;
    private final LocoutStockSource locoutStockSource;
    private final ExecutionConvert executionConvert;
    private final DataAccessScope dataAccessScope;
    private final ILocoutJobService jobService;
    private final ILocoutJobPickItemService pickService;
    private final ILocoutJobReviewItemService reviewService;
    private final ILocoutLoadItemService loadItemService;
    private final ICustomerService customerService;
    private final StockLedger stockLedger;
    private final LocoutJobProgress locoutJobProgress;

    @Override
    public PageResult<ReviewRow> doPageGrid(ExecutionPageQuery param) {
        locoutJobGuard.readable(param.getWarehouseId());
        return reviewService.listReviews(param);
    }

    @Override
    public ReviewDetail doScanJob(String warehouseId, String locoutJobNo) {
        locoutJobGuard.readable(warehouseId);
        var job = jobService.getOneOpt(Wrappers.<LocoutJob>lambdaQuery()
                        .eq(LocoutJob::getWarehouseId, warehouseId).eq(LocoutJob::getLocoutJobNo, locoutJobNo))
                .filter(it -> it.getLocoutJobNo().equals(locoutJobNo))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "请输入当前仓库的完整作业单号"));
        dataAccessScope.requireVisible(job.getSysOrgCode(), job.getCreateId());
        var result = executionConvert.toDetail(job);
        result.setEntrusterName(customerService.getOptById(job.getEntrusterId()).map(Customer::getCustomerName).orElse(null));
        var query = new ExecutionPageQuery();
        query.setWarehouseId(warehouseId);
        query.setLocoutJobId(job.getLocoutJobId());
        result.setCodes(pickService.listReviewCodes(job.getLocoutJobId()));
        result.setItems(pickService.listJobPicks(query).stream()
                .filter(row -> row.getLocoutStatus() != LocoutStatusEnum.VOID.getCode().intValue()).toList());
        return result;
    }

    @Override
    @Transactional
    public void doConfirm(ReviewConfirmParam param) {
        locoutJobGuard.lock(param.getWarehouseId());
        var job = locoutJobGuard.job(param.getWarehouseId(), param.getLocoutJobId());
        var key = "PACKING/" + job.getLocoutJobId() + "/" + param.getEventKey();
        var hash = stockLedger.hash(param);
        if (duplicate(key, hash)) {
            return;
        }
        if (job.getLocoutStatus() != LocoutStatusEnum.PICKED && job.getLocoutStatus() != LocoutStatusEnum.REVIEWING) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "整张作业拣齐后才能复核，不允许超量复核");
        }
        var pick = pickService.getOptById(param.getLocoutJobPickItemId())
                .filter(row -> job.getLocoutJobId().equals(row.getLocoutJobId()))
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "拣货记录不属于当前作业"));
        LocoutJobGuard.requireVersion(param.getVersion(), pick.getVersion());
        review(job, pick, param.getQty(), param.getBarcode(), key, hash);
        locoutJobProgress.refresh(job.getLocoutJobId());
    }

    @Override
    @Transactional
    public void doAuto(ReviewAutoParam param) {
        locoutJobGuard.lock(param.getWarehouseId());
        var job = locoutJobGuard.job(param.getWarehouseId(), param.getLocoutJobId());
        var key = "AUTO/" + job.getLocoutJobId() + "/" + param.getEventKey();
        var hash = stockLedger.hash(param);
        if (duplicate(key, hash)) {
            return;
        }
        LocoutJobGuard.requireVersion(param.getVersion(), job.getVersion());
        if (job.getLocoutStatus() != LocoutStatusEnum.PICKED || reviewService.exists(Wrappers.<LocoutJobReviewItem>lambdaQuery()
                .eq(LocoutJobReviewItem::getLocoutJobId, job.getLocoutJobId())
                .ne(LocoutJobReviewItem::getLocoutStatus, LocoutStatusEnum.VOID))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "请整单拣齐且尚未复核时使用自动复核");
        }
        if (job.getLocoutJobWaveId() != null) {
            if (!Boolean.TRUE.equals(param.getSorted())) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "合拣货物须确认已按作业分货");
            }
            job.setSortId(SecurityUtil.requireLoginUser().getSysUserId());
            job.setSortTime(LocalDateTime.now());
            if (!jobService.updateById(job)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
        var lines = pickService.list(Wrappers.<LocoutJobPickItem>lambdaQuery()
                .eq(LocoutJobPickItem::getLocoutJobId, job.getLocoutJobId())
                .ne(LocoutJobPickItem::getLocoutStatus, LocoutStatusEnum.VOID));
        if (lines.isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "缺少拣货记录");
        }
        for (var pick : lines) {
            review(job, pick, pick.getPickQty(), null, key, hash);
        }
        locoutJobProgress.refresh(job.getLocoutJobId());
    }

    private boolean duplicate(String key, String hash) {
        var previous = reviewService.list(Wrappers.<LocoutJobReviewItem>lambdaQuery()
                .select(LocoutJobReviewItem::getRequestHash).eq(LocoutJobReviewItem::getEventKey, key));
        if (previous.stream().anyMatch(row -> !hash.equals(row.getRequestHash()))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "复核执行标识重复且内容不同");
        }
        return !previous.isEmpty();
    }

    private void review(LocoutJob job, LocoutJobPickItem pick, BigDecimal qty, String barcode, String key, String hash) {
        dataAccessScope.requireVisible(pick.getSysOrgCode(), pick.getCreateId());
        if (pick.getExceptionReason() != null || pick.getLocoutStatus() != LocoutStatusEnum.PICKED
                && pick.getLocoutStatus() != LocoutStatusEnum.REVIEWING) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "该明细存在异常或已复核");
        }
        var stock = locoutStockSource.held(job, pick.getLocoutJobTaskItemId(), pick.getTargetStockItemId(),
                pick.getTargetStockUsedId(), StockStageEnum.REVIEW, pick.getPickQty());
        if (barcode != null) {
            locoutStockSource.checkSku(locoutStockSource.origin(stock), barcode);
        }
        if (qty.stripTrailingZeros().scale() > locoutStockSource.precision(stock.getQtyUnit())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "复核数量超出主单位精度");
        }
        var part = LocoutExecutionMeasure.pick(pick).subtract(LocoutExecutionMeasure.review(pick)).take(qty);
        var row = executionConvert.toEntity(pick);
        LocoutExecutionMeasure.review(row, part);
        LocoutExecutionMeasure.load(row, new StockMeasure(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
        row.setEventKey(key);
        row.setRequestHash(hash);
        row.setLocoutStatus(LocoutStatusEnum.REVIEWED);
        row.setReviewMode(barcode == null ? ReviewModeEnum.AUTO : ReviewModeEnum.PACKING);
        row.setBarcode(barcode);
        row.setReviewId(SecurityUtil.requireLoginUser().getSysUserId());
        row.setReviewTime(LocalDateTime.now());
        if (!reviewService.save(row)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
    }

    @Override
    @Transactional
    public void doCancel(ReviewCancelParam param) {
        locoutJobGuard.lock(param.getWarehouseId());
        var versions = LocoutJobGuard.versions(param.getItems());
        var rows = reviewService.listByIds(versions.keySet());
        if (rows.size() != versions.size() || loadItemService.exists(Wrappers.<LocoutLoadItem>lambdaQuery()
                .in(LocoutLoadItem::getLocoutJobReviewItemId, versions.keySet())
                .ne(LocoutLoadItem::getLocoutStatus, LocoutStatusEnum.VOID))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "复核记录不存在或已有装车引用");
        }
        Set<String> affected = new LinkedHashSet<>();
        for (var row : rows) {
            var job = locoutJobGuard.job(param.getWarehouseId(), row.getLocoutJobId());
            dataAccessScope.requireVisible(row.getSysOrgCode(), row.getCreateId());
            LocoutJobGuard.requireVersion(versions.get(row.getLocoutJobReviewItemId()), row.getVersion());
            if (job.getLocoutStatus() != LocoutStatusEnum.REVIEWED && job.getLocoutStatus() != LocoutStatusEnum.REVIEWING
                    || row.getLocoutStatus() != LocoutStatusEnum.REVIEWED || row.getLoadQty().signum() != 0) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "当前作业或所选明细不允许撤销复核");
            }
            row.setLocoutStatus(LocoutStatusEnum.VOID);
            row.setCancelTime(LocalDateTime.now());
            row.setCancelId(SecurityUtil.requireLoginUser().getSysUserId());
            if (!reviewService.updateById(row)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
            affected.add(job.getLocoutJobId());
        }
        affected.forEach(locoutJobProgress::refresh);
    }
}
