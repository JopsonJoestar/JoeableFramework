package com.joeableframework.ecwms.modules.locin.facade.support;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.catalog.PartnerCatalog;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.stream.Stream;

/** 入库单据锁定仓库后检查作业的委托服务和合作关系。 */
@Component
@RequiredArgsConstructor
public class LocinCatalog {

    private final DataAccessScope dataAccessScope;
    private final IWarehouseService warehouseService;
    private final PartnerCatalog partnerCatalog;

    public Warehouse lockWarehouse(String warehouseId) {
        var warehouse = warehouseService.getByIdForUpdate(warehouseId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "仓库不存在"));
        dataAccessScope.requireVisible(warehouse.getSysOrgCode(), warehouse.getCreateId());
        return warehouse;
    }

    public void checkJob(LocinJob job) {
        String entruster = job.getEntrusterId();
        dataAccessScope.requireService(job.getWarehouseId(), entruster);
        partnerCatalog.requirePartner(entruster, job.getSupplierId(), CustomerTypeEnum.SUPPLIER);
        partnerCatalog.requirePartner(entruster, job.getCarrierId(), CustomerTypeEnum.CARRIER);
        Stream.of(job.getLoadingTeamId(), job.getForkliftTeamId(), job.getCraneProviderId(), job.getTallyCompanyId())
                .filter(Objects::nonNull).distinct().forEach(id -> partnerCatalog.requirePartner(entruster, id, CustomerTypeEnum.PROVIDER));
    }
}
