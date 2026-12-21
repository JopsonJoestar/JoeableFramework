package com.joeableframework.ecwms.modules.locner.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocnerCountMethodEnum;
import com.joeableframework.ecwms.common.enums.LocnerCountStatusEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.locner.convert.LocnerCountConvert;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountActionParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountRecordParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountRecountParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountSettleParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.LocnerCountCreateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.LocnerCountPageQuery;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.LocnerCountUpdateParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.CountOption;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.LocnerCountDetail;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCount;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCountItem;
import com.joeableframework.ecwms.modules.locner.facade.ILocnerCountFacade;
import com.joeableframework.ecwms.modules.locner.facade.support.LocnerCountCatalog;
import com.joeableframework.ecwms.modules.locner.facade.support.LocnerCountPosting;
import com.joeableframework.ecwms.modules.locner.facade.support.LocnerCountRoundTracker;
import com.joeableframework.ecwms.modules.locner.facade.support.LocnerCountScope;
import com.joeableframework.ecwms.modules.locner.facade.support.LocnerCountViewAssembler;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.locner.service.ILocnerCountService;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LocnerCountFacade implements ILocnerCountFacade {

    private final DataAccessScope dataAccessScope;
    private final StockCapacity stockCapacity;
    private final StockLedger stockLedger;
    private final ILocnerCountService countService;
    private final LocnerCountConvert locnerCountConvert;
    private final LocnerCountScope locnerCountScope;
    private final LocnerCountRoundTracker locnerCountRoundTracker;
    private final LocnerCountViewAssembler locnerCountViewAssembler;
    private final LocnerCountGuard locnerCountGuard;
    private final LocnerCountCatalog locnerCountCatalog;
    private final LocnerCountPosting locnerCountPosting;

    @Override
    public R<PageResult<LocnerCountDetail>> doPageGrid(LocnerCountPageQuery query) {
        var page = countService.listPage(query);
        return R.ok(new PageResult<>(locnerCountViewAssembler.summaries(page.getItems()), page.getTotal()));
    }

    @Override
    public R<LocnerCountDetail> doGetById(String locnerCountId, String barcode) {
        return R.ok(locnerCountViewAssembler.detail(visible(locnerCountId), barcode, true));
    }

    @Override
    public R<List<LocnerCountDetail>> doTasks(String warehouseId) {
        dataAccessScope.requireWarehouse(warehouseId);
        var user = SecurityUtil.requireLoginUser();
        var tasks = countService.list(Wrappers.<LocnerCount>lambdaQuery()
                .eq(LocnerCount::getWarehouseId, warehouseId)
                .isNull(LocnerCount::getParentCountId)
                .eq(LocnerCount::getLocnerCountStatus, LocnerCountStatusEnum.PLANNED)
                .and(q -> q.isNull(LocnerCount::getCounterId).or().eq(LocnerCount::getCounterId, user.getSysUserId()))
                .orderByAsc(LocnerCount::getPlannedTime));
        return R.ok(locnerCountViewAssembler.summaries(tasks.stream().filter(task ->
                DataAccessScope.visible(user, task.getSysOrgCode(), task.getCreateId())).toList()));
    }

    @Override
    public R<LocnerCountDetail> doDetail(String locnerCountId, String barcode) {
        var count = visible(locnerCountId);
        requireCounter(count);
        return R.ok(locnerCountViewAssembler.detail(count, barcode, false));
    }

    @Override
    public R<List<CountOption>> doOptions(String locnerCountId, String barcode) {
        var count = visible(locnerCountId);
        requireCounter(count);
        requireStatus(count, LocnerCountStatusEnum.PLANNED);
        return R.ok(locnerCountCatalog.options(count, barcode));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doCreate(LocnerCountCreateParam param) {
        var warehouse = stockCapacity.lockWarehouse(param.getWarehouseId());
        var count = locnerCountConvert.toEntity(param);
        locnerCountScope.validate(count);
        count.setLocnerCountNo(countService.getNextNumber(warehouse));
        count.setSysOrgCode(warehouse.getSysOrgCode());
        if (!countService.save(count)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        return R.ok(count.getLocnerCountId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doUpdateById(LocnerCountUpdateParam param) {
        var count = lock(param.getLocnerCountId()).getCount();
        requireStatus(count, LocnerCountStatusEnum.DRAFT);
        if (!Objects.equals(param.getVersion(), count.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        if (!count.getWarehouseId().equals(param.getWarehouseId())) {
            throw new BusinessException(ResultCode.IMMUTABLE_FIELD, "盘点仓库不可更改");
        }
        locnerCountConvert.toEntity(param, count);
        locnerCountScope.validate(count);
        if (!countService.updateById(count)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(count.getLocnerCountId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doPlan(CountActionParam param) {
        var work = lock(param.getLocnerCountId());
        var count = work.getCount();
        requireStatus(count, LocnerCountStatusEnum.DRAFT);
        if (!Objects.equals(param.getVersion(), count.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        locnerCountGuard.checkRead(count.getWarehouseId());
        var lines = locnerCountScope.snapshot(count, work.getWarehouse(), null);
        locnerCountRoundTracker.saveLines(lines);
        count.setLocnerCountStatus(LocnerCountStatusEnum.PLANNED);
        count.setPlannedTime(LocalDateTime.now());
        if (!countService.updateById(count)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<LocnerCountDetail> doClaim(CountActionParam param) {
        var count = lock(param.getLocnerCountId()).getCount();
        requireStatus(count, LocnerCountStatusEnum.PLANNED);
        if (count.getCounterId() == null) {
            if (count.getLocnerCountMethod() != LocnerCountMethodEnum.BLIND) {
                locnerCountGuard.checkRead(count.getWarehouseId());
            }
            if (!Objects.equals(param.getVersion(), count.getVersion())) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
            count.setCounterId(SecurityUtil.requireLoginUser().getSysUserId());
            if (!countService.updateById(count)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        } else {
            requireCounter(count);
        }
        return R.ok(locnerCountViewAssembler.detail(count, null, false));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<LocnerCountDetail> doRecord(CountRecordParam param) {
        var work = lock(param.getLocnerCountId());
        var count = work.getCount();
        requireCounter(count);
        var hash = stockLedger.hash(param);
        if (locnerCountRoundTracker.recorded(count, param.getRequestKey(), hash)) {
            return R.ok(locnerCountViewAssembler.detail(count, null, false));
        }
        requireStatus(count, LocnerCountStatusEnum.PLANNED);
        if (!Objects.equals(param.getVersion(), count.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        locnerCountRoundTracker.record(count, work.getWarehouse(), param, hash);
        if (!countService.updateById(count)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(locnerCountViewAssembler.detail(count, null, false));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<LocnerCountDetail> doRecount(CountRecountParam param) {
        var work = lock(param.getLocnerCountId());
        var count = work.getCount();
        requireStatus(count, LocnerCountStatusEnum.COUNTED);
        if (!Objects.equals(param.getVersion(), count.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        locnerCountGuard.checkRead(count.getWarehouseId());
        var rows = locnerCountRoundTracker.items(count.getLocnerCountId());
        var ids = param.getCountGroupIds() == null || param.getCountGroupIds().isEmpty()
                ? rows.stream().map(LocnerCountItem::getCountGroupId).collect(Collectors.toSet())
                : Set.copyOf(param.getCountGroupIds());
        locnerCountRoundTracker.refresh(count, work.getWarehouse(), rows, ids);
        if (!countService.updateById(count)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(locnerCountViewAssembler.detail(count, null, true));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<LocnerCountDetail> doSettle(CountSettleParam param) {
        var work = lock(param.getLocnerCountId());
        var count = work.getCount();
        locnerCountGuard.checkRead(count.getWarehouseId());
        var hash = stockLedger.hash(param);
        if (param.getRequestKey().equals(count.getSettleKey())) {
            if (!hash.equals(count.getSettleHash())) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "该审核执行键已用于不同内容");
            }
            return R.ok(locnerCountViewAssembler.detail(count, null, true));
        }
        requireStatus(count, LocnerCountStatusEnum.COUNTED);
        if (!Objects.equals(param.getVersion(), count.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        var rows = locnerCountRoundTracker.items(count.getLocnerCountId());
        // 漂移组必须提交新的复盘任务。此次请求正常返回待盘状态，不执行差异过账。
        if (!locnerCountRoundTracker.refresh(count, work.getWarehouse(), rows, Set.of())) {
            locnerCountPosting.settle(count, work.getWarehouse(), rows, param);
            count.setLocnerCountStatus(LocnerCountStatusEnum.COMPLETED);
            count.setAuditId(SecurityUtil.requireLoginUser().getSysUserId());
            count.setAuditTime(LocalDateTime.now());
            count.setSettleKey(param.getRequestKey());
            count.setSettleHash(hash);
        }
        if (!countService.updateById(count)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(locnerCountViewAssembler.detail(count, null, true));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doCancel(CountActionParam param) {
        var work = lock(param.getLocnerCountId());
        var count = work.getCount();
        if (count.getLocnerCountStatus() == LocnerCountStatusEnum.COMPLETED
                || count.getLocnerCountStatus() == LocnerCountStatusEnum.VOID) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "已结束的盘点单不可作废");
        }
        if (!Objects.equals(param.getVersion(), count.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        // 作废仅释放本单冻结，不返回账面数据。已领取盲盘且有作废权限的人员也可以终止任务。
        if (Boolean.TRUE.equals(count.getFreezeScope())) {
            locnerCountPosting.release(count, work.getWarehouse(), locnerCountRoundTracker.items(count.getLocnerCountId()));
        }
        count.setLocnerCountStatus(LocnerCountStatusEnum.VOID);
        if (!countService.updateById(count)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    private LocnerCount visible(String id) {
        var count = countService.getOptById(id)
                .filter(row -> row.getParentCountId() == null)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "未找到盘点单"));
        dataAccessScope.requireVisible(count.getSysOrgCode(), count.getCreateId());
        dataAccessScope.requireWarehouse(count.getWarehouseId());
        return count;
    }

    @Value
    private static class Work {
        Warehouse warehouse;
        LocnerCount count;
    }

    private Work lock(String id) {
        var warehouse = stockCapacity.lockWarehouse(visible(id).getWarehouseId());
        var count = countService.getRootForUpdate(warehouse.getWarehouseId(), id)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "未找到盘点单"));
        return new Work(warehouse, count);
    }

    private static void requireCounter(LocnerCount count) {
        if (!SecurityUtil.requireLoginUser().getSysUserId().equals(count.getCounterId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "请先领取该盘点任务");
        }
    }

    private static void requireStatus(LocnerCount count, LocnerCountStatusEnum expected) {
        if (count.getLocnerCountStatus() != expected) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "盘点状态已改变，请刷新后操作");
        }
    }
}
