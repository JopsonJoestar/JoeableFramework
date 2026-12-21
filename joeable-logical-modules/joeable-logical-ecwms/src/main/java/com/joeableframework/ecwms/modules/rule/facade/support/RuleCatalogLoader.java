package com.joeableframework.ecwms.modules.rule.facade.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.common.enums.RuleCodeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WarehouseEntruster;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRoleService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuService;
import com.joeableframework.ecwms.modules.basedata.service.IWareZoneService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseEntrusterService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.rule.catalog.RuleCatalog;
import com.joeableframework.ecwms.modules.rule.catalog.RuleKind;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleRow;
import com.joeableframework.ecwms.modules.rule.engine.RuleSchedule;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** 规则只能引用当前仓库的库区和可服务的委托人。跨组织不返回完整档案。 */
@Component
@RequiredArgsConstructor
public class RuleCatalogLoader {

    private final DataAccessScope dataAccessScope;
    private final AuditNameResolver auditNameResolver;
    private final IWarehouseService warehouseService;
    private final ICustomerService customerService;
    private final ICustomerRoleService customerRoleService;
    private final ISkuService skuService;
    private final IWareZoneService wareZoneService;
    private final IWarehouseEntrusterService warehouseEntrusterService;

    Warehouse lock(String warehouseId) {
        var warehouse = warehouseService.getByIdForUpdate(warehouseId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        dataAccessScope.requireVisible(warehouse.getSysOrgCode(), warehouse.getCreateId());
        return warehouse;
    }

    void requireVisible(RuleRow row) {
        dataAccessScope.requireVisible(row.getSysOrgCode(), row.getCreateId());
        dataAccessScope.visibleWarehouse(row.getWarehouseId());
    }

    void describe(List<RuleRow> rows) {
        if (rows.isEmpty()) {
            return;
        }
        var warehouseIds = rows.stream().map(RuleRow::getWarehouseId).collect(Collectors.toSet());
        var warehouses = warehouseService.listByIds(warehouseIds).stream()
                .collect(Collectors.toMap(Warehouse::getWarehouseId, Warehouse::getWarehouseName));
        var served = warehouseEntrusterService.list(Wrappers.<WarehouseEntruster>lambdaQuery()
                        .in(WarehouseEntruster::getWarehouseId, warehouseIds).eq(WarehouseEntruster::getEnabled, true))
                .stream().collect(Collectors.groupingBy(WarehouseEntruster::getWarehouseId,
                        Collectors.mapping(WarehouseEntruster::getEntrusterId, Collectors.toSet())));
        var customerIds = rows.stream().flatMap(r -> Stream.of(r.getEntrusterId(), r.getCarrierId()))
                .filter(Objects::nonNull).collect(Collectors.toSet());
        var login = SecurityUtil.requireLoginUser();
        var customers = customerService.listByIds(customerIds).stream()
                .collect(Collectors.toMap(Customer::getCustomerId, c -> c));
        var skus = skuService.listByIds(rows.stream().map(RuleRow::getSkuId)
                        .filter(Objects::nonNull).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Sku::getSkuId, Sku::getSkuName));
        for (var row : rows) {
            row.setWarehouseName(warehouses.get(row.getWarehouseId()));
            if (row.getEntrusterId() != null && served.getOrDefault(row.getWarehouseId(), Set.of()).contains(row.getEntrusterId())) {
                var client = customers.get(row.getEntrusterId());
                row.setEntrusterName(client == null ? null : client.getCustomerName());
                row.setSkuName(skus.get(row.getSkuId()));
            }
            var carrier = customers.get(row.getCarrierId());
            if (carrier != null && DataAccessScope.visible(login, carrier.getSysOrgCode(), carrier.getCreateId())) {
                row.setCarrierName(carrier.getCustomerName());
            }
        }
        auditNameResolver.fillAudit(rows);
    }

    Map<String, String> customerNames(Set<String> ids) {
        return customerService.listByIds(ids).stream()
                .collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
    }

    Sku requireProduct(String entrusterId, String skuId) {
        return skuService.getOptById(skuId)
                .filter(s -> Boolean.TRUE.equals(s.getEnabled()) && s.getEntrusterId().equals(entrusterId))
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "商品已停用或不属于所选委托人"));
    }

    void requireCarrier(String customerId) {
        Customer carrier = customerService.getOptById(customerId)
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择有效承运商"));
        dataAccessScope.requireVisible(carrier.getSysOrgCode(), carrier.getCreateId());
        if (!Boolean.TRUE.equals(carrier.getEnabled())
                || !customerRoleService.existsByCustomerIdAndCustomerType(customerId, CustomerTypeEnum.CARRIER)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择有效承运商");
        }
    }

    void validate(RuleCatalog catalog, RuleRow row, boolean running) {
        var warehouse = dataAccessScope.requireWarehouse(row.getWarehouseId());
        if (row.getEntrusterId() != null) {
            dataAccessScope.requireService(row.getWarehouseId(), row.getEntrusterId());
        }
        if (catalog.kind() == RuleKind.WAVE) {
            if (row.getCarrierId() != null) {
                requireCarrier(row.getCarrierId());
            }
            RuleSchedule.preview(row.getCronExpression(), ZonedDateTime.now(ZoneId.of(warehouse.getTimeZone())));
        } else {
            if (row.getSkuId() != null) {
                if (row.getEntrusterId() == null) {
                    throw new BusinessException(ResultCode.INVALID_ARGUMENT, "商品规则必须限定委托人");
                }
                requireProduct(row.getEntrusterId(), row.getSkuId());
            }
        }
        catalog.validate(row.getItems(), running);
        for (var step : row.getItems()) {
            if (step.getRuleCode() == RuleCodeEnum.ZONE) {
                var ids = ((List<?>) step.getRuleParams().get("wareZoneIds")).stream().map(String.class::cast).toList();
                var zones = wareZoneService.listByIds(ids);
                if (zones.size() != ids.size() || zones.stream().anyMatch(z -> !row.getWarehouseId().equals(z.getWarehouseId())
                        || step.getEnabled() && !Boolean.TRUE.equals(z.getEnabled()))) {
                    throw new BusinessException(ResultCode.INVALID_ARGUMENT, "库区必须属于当前仓库且可用");
                }
                zones.forEach(z -> dataAccessScope.requireVisible(z.getSysOrgCode(), z.getCreateId()));
            }
        }
    }
}
