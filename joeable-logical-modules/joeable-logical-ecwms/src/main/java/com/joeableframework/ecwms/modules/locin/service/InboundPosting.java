package com.joeableframework.ecwms.modules.locin.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRelation;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRole;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRelationService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRoleService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/** 入库写事务统一按仓库、订单、作业顺序串行，锁定后校验最新作用域和作业进度。 */
@Service
@RequiredArgsConstructor
public class InboundPosting {

    private final BaseAccess baseAccess;
    private final IWarehouseService warehouseService;
    private final ILocinOrderService locinOrderService;
    private final ILocinJobService locinJobService;
    private final ILocinJobTaskItemService locinJobTaskItemService;
    private final ICustomerRelationService customerRelationService;
    private final ICustomerRoleService customerRoleService;
    private final ICustomerService customerService;

    public LocinJob requireJob(String locinJobId) {
        var job = locinJobService.getOptById(locinJobId).orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        baseAccess.requireVisible(job.getSysOrgCode(), job.getCreateId());
        baseAccess.requireService(job.getWarehouseId(), job.getEntrusterId());
        return job;
    }

    public LocinJob lockJob(String locinJobId) {
        var initial = requireJob(locinJobId);
        var warehouse = warehouseService.getOneOpt(Wrappers.<Warehouse>lambdaQuery()
                .eq(Warehouse::getWarehouseId, initial.getWarehouseId()).last("FOR UPDATE"))
                .filter(row -> Boolean.TRUE.equals(row.getEnabled()))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_DISABLED));
        if (initial.getLocinOrderId() != null) {
            locinOrderService.getByIdForUpdate(initial.getLocinOrderId())
                    .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE));
        }
        var job = locinJobService.getByIdForUpdate(locinJobId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        if (!warehouse.getWarehouseId().equals(job.getWarehouseId()) || !warehouse.getSysOrgCode().equals(job.getSysOrgCode())
                || !Objects.equals(initial.getLocinOrderId(), job.getLocinOrderId())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        baseAccess.requireVisible(job.getSysOrgCode(), job.getCreateId());
        baseAccess.requireService(job.getWarehouseId(), job.getEntrusterId());
        if (job.getLocinStatus() == LocinStatusEnum.DRAFT || job.getLocinStatus() == LocinStatusEnum.VOID) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "请先审核有效作业");
        }
        return job;
    }

    public void checkVersion(LocinJob job, Long version) {
        if (!job.getVersion().equals(version)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    public void requireOwner(LocinJob job, String shipperId) {
        if (!customerService.exists(Wrappers.<Customer>lambdaQuery().eq(Customer::getCustomerId, shipperId)
                .eq(Customer::getEnabled, true))
                || !customerRoleService.exists(Wrappers.<CustomerRole>lambdaQuery().eq(CustomerRole::getCustomerId, shipperId)
                .eq(CustomerRole::getCustomerType, CustomerTypeEnum.SHIPPER))
                || !job.getEntrusterId().equals(shipperId) && !customerRelationService.exists(Wrappers.<CustomerRelation>lambdaQuery()
                .eq(CustomerRelation::getEntrusterId, job.getEntrusterId())
                .eq(CustomerRelation::getCustomerId, shipperId)
                .eq(CustomerRelation::getCustomerType, CustomerTypeEnum.SHIPPER).eq(CustomerRelation::getEnabled, true))) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "作业货主或合作关系已失效");
        }
    }

    public static LocinStatusEnum taskStatus(LocinJobTaskItem task) {
        var received = Objects.requireNonNullElse(task.getActQty(), BigDecimal.ZERO);
        var stored = Objects.requireNonNullElse(task.getPutQty(), BigDecimal.ZERO);
        if (stored.signum() < 0 || received.compareTo(stored) < 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "累计上架量超过实收量");
        }
        if (!Boolean.TRUE.equals(task.getForced()) && received.compareTo(task.getTaskQty()) < 0) {
            return received.signum() == 0 ? LocinStatusEnum.AUDITED : LocinStatusEnum.RECEIVING;
        }
        if (stored.signum() == 0) {
            return LocinStatusEnum.RECEIVED;
        }
        return stored.compareTo(received) == 0 ? LocinStatusEnum.STORED : LocinStatusEnum.STORING;
    }

    public void refresh(LocinJob job) {
        var items = locinJobTaskItemService.list(Wrappers.<LocinJobTaskItem>lambdaQuery()
                .eq(LocinJobTaskItem::getLocinJobId, job.getLocinJobId()));
        var status = jobStatus(items);
        job.setLocinStatus(status);
        if (status == LocinStatusEnum.STORED) {
            if (job.getPutTime() == null) {
                job.setPutTime(LocalDateTime.now());
            }
        } else {
            job.setPutTime(null);
        }
        if (!locinJobService.updateById(job)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    public static LocinStatusEnum jobStatus(List<LocinJobTaskItem> items) {
        boolean receiving = false;
        boolean started = false;
        boolean stored = false;
        boolean pending = false;
        for (var task : items) {
            var status = taskStatus(task);
            receiving |= status == LocinStatusEnum.AUDITED || status == LocinStatusEnum.RECEIVING;
            started |= status != LocinStatusEnum.AUDITED;
            stored |= status == LocinStatusEnum.STORING || status == LocinStatusEnum.STORED;
            pending |= status == LocinStatusEnum.STORING || status == LocinStatusEnum.RECEIVED
                    && task.getActQty() != null && task.getActQty().signum() > 0;
        }
        if (receiving || !started) {
            return started ? LocinStatusEnum.RECEIVING : LocinStatusEnum.AUDITED;
        }
        if (!stored) {
            return LocinStatusEnum.RECEIVED;
        }
        return pending ? LocinStatusEnum.STORING : LocinStatusEnum.STORED;
    }
}
