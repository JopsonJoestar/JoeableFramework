package com.joeableframework.ecwms.modules.locin.facade.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRelation;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRole;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRelationService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRoleService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobService;
import com.joeableframework.ecwms.modules.locin.service.ILocinOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Objects;

/** 入库写事务统一按仓库、订单、作业顺序串行，锁定后校验最新作用域和作业进度。 */
@Component
@RequiredArgsConstructor
public class LocinJobGuard {

    private final DataAccessScope dataAccessScope;
    private final IWarehouseService warehouseService;
    private final ILocinOrderService locinOrderService;
    private final ILocinJobService locinJobService;
    private final ICustomerRelationService customerRelationService;
    private final ICustomerRoleService customerRoleService;
    private final ICustomerService customerService;

    public LocinJob requireJob(String locinJobId) {
        var job = locinJobService.getOptById(locinJobId).orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        dataAccessScope.requireVisible(job.getSysOrgCode(), job.getCreateId());
        dataAccessScope.requireService(job.getWarehouseId(), job.getEntrusterId());
        return job;
    }

    public LocinJob lockJob(String locinJobId) {
        var initial = requireJob(locinJobId);
        var warehouse = warehouseService.getByIdForUpdate(initial.getWarehouseId())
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
        dataAccessScope.requireVisible(job.getSysOrgCode(), job.getCreateId());
        dataAccessScope.requireService(job.getWarehouseId(), job.getEntrusterId());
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
}
