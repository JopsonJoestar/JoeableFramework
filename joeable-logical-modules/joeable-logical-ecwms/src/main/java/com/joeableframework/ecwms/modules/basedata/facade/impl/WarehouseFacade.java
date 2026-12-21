package com.joeableframework.ecwms.modules.basedata.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.convert.WarehouseConvert;
import com.joeableframework.ecwms.modules.basedata.convert.WarehouseEntrusterConvert;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseEntrusterParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehousePageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WarehouseUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.OrgOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.WarehouseRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WarehouseEntruster;
import com.joeableframework.ecwms.modules.basedata.facade.IWarehouseFacade;
import com.joeableframework.ecwms.modules.basedata.facade.support.BaseDataUniqueKey;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IWareZoneService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseEntrusterService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WarehouseFacade implements IWarehouseFacade {

    private final IWarehouseService warehouseService;
    private final IWarehouseEntrusterService warehouseEntrusterService;
    private final IWareZoneService wareZoneService;
    private final ICustomerService customerService;
    private final DataAccessScope dataAccessScope;
    private final AuditNameResolver auditNameResolver;
    private final WarehouseConvert warehouseConvert;
    private final WarehouseEntrusterConvert warehouseEntrusterConvert;

    @Override
    public R<PageResult<WarehouseRow>> doPageGrid(WarehousePageQuery query) {
        var page = warehouseService.listPage(query);
        var rows = page.getItems().stream().map(warehouseConvert::toRow).toList();
        var organizations = dataAccessScope.listOrganizations().stream()
                .collect(Collectors.toMap(OrgOption::getSysOrgId, OrgOption::getSysOrgName));
        rows.forEach(row -> row.setSysOrgName(organizations.get(row.getSysOrgId())));
        auditNameResolver.fillAudit(rows);
        return R.ok(new PageResult<>(rows, page.getTotal()));
    }

    @Override
    @Transactional(readOnly = true)
    public R<WarehouseRow> doGetById(String warehouseId) {
        WarehouseRow result = warehouseConvert.toRow(dataAccessScope.visibleWarehouse(warehouseId));
        auditNameResolver.fillAudit(List.of(result));
        var links = warehouseEntrusterService.listByWarehouseId(warehouseId);
        // 只从该仓库的绑定关系提取客户主键。跨组织回显不返回客户档案及其子资料。
        var customers = customerService.listIdentitiesByIds(links.stream().map(WarehouseEntruster::getEntrusterId).toList())
                .stream().collect(Collectors.toMap(Customer::getCustomerId, Function.identity()));
        var loginUser = SecurityUtil.requireLoginUser();
        boolean canBind = dataAccessScope.hasPermission("Ecwms:BaseData:Warehouse:Entruster");
        result.setEntrusters(links.stream().map(link -> {
            var row = warehouseEntrusterConvert.toRow(link);
            Customer customer = customers.get(link.getEntrusterId());
            boolean visible = customer != null && DataAccessScope.visible(loginUser, customer.getSysOrgCode(), customer.getCreateId());
            row.setEditable(canBind && visible);
            if (!visible) {
                row.setRemark(null);
            }
            if (customer != null) {
                row.setCustomerCode(customer.getCustomerCode());
                row.setCustomerName(customer.getCustomerName());
            }
            return row;
        }).toList());
        return R.ok(result);
    }

    @Override
    @Transactional
    public R<String> doCreate(WarehouseCreateParam param) {
        Warehouse warehouse = warehouseConvert.toEntity(param);
        warehouse.setSysOrgCode(dataAccessScope.requireOrgCode(param.getSysOrgId()));
        if (warehouseService.existsByWarehouseCode(param.getWarehouseCode())) {
            return R.fail(ResultCode.DUPLICATE_RECORD, "仓库编码已存在");
        }
        validateTimeZone(warehouse.getTimeZone());
        if (!BaseDataUniqueKey.unique(warehouse, warehouseService::save)) {
            return R.fail(ResultCode.DATA_WRITE_FAILED);
        }
        saveEntrusters(warehouse, param.getEntrusters());
        return R.ok(warehouse.getWarehouseId());
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doUpdateById(WarehouseUpdateParam param) {
        Warehouse warehouse = dataAccessScope.visibleWarehouse(param.getWarehouseId());
        if (!param.getVersion().equals(warehouse.getVersion())) {
            return R.fail(ResultCode.VERSION_CONFLICT);
        }
        if (!warehouse.getWarehouseCode().equals(param.getWarehouseCode())) {
            return R.fail(ResultCode.IMMUTABLE_FIELD, "仓库编码创建后不可修改");
        }
        if (!warehouse.getSysOrgId().equals(param.getSysOrgId())
                && (wareZoneService.existsByWarehouseId(warehouse.getWarehouseId())
                || warehouseEntrusterService.existsByWarehouseId(warehouse.getWarehouseId()))) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "已建库区或已绑定委托人的仓库不能变更所属组织");
        }
        validateTimeZone(param.getTimeZone());
        warehouseConvert.toEntity(param, warehouse);
        warehouse.setSysOrgCode(dataAccessScope.requireOrgCode(param.getSysOrgId()));
        if (!warehouseService.updateById(warehouse)) {
            return R.fail(ResultCode.VERSION_CONFLICT);
        }
        saveEntrusters(warehouse, param.getEntrusters());
        return R.ok(warehouse.getWarehouseId());
    }

    @Override
    @Transactional
    public R<Boolean> doEnabledById(WarehouseEnabledParam param) {
        Warehouse warehouse = dataAccessScope.visibleWarehouse(param.getWarehouseId());
        return param.getVersion().equals(warehouse.getVersion())
                && warehouseService.updateEnabledById(warehouse, param.getEnabled())
                ? R.ok(param.getEnabled()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Void> doDeleteById(WarehouseDeleteParam param) {
        String id = param.getWarehouseId();
        if (!param.getVersion().equals(dataAccessScope.visibleWarehouse(id).getVersion())) {
            return R.fail(ResultCode.VERSION_CONFLICT);
        }
        if (warehouseService.existsLocinOrStockReference(id)) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "仓库已被入库或库存引用");
        }
        if (wareZoneService.existsByWarehouseId(id) || warehouseEntrusterService.existsByWarehouseId(id)) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "请先移除该仓库的库区和服务委托人");
        }
        return warehouseService.deleteById(id) ? R.ok() : R.fail(ResultCode.RESOURCE_NOT_FOUND);
    }


    private static void validateTimeZone(String timeZone) {
        try {
            ZoneId.of(timeZone);
        } catch (DateTimeException ex) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "业务时区无效");
        }
    }

    private void saveEntrusters(Warehouse warehouse, List<WarehouseEntrusterParam> changes) {
        if (changes == null || changes.isEmpty()) {
            return;
        }
        if (!dataAccessScope.hasPermission("Ecwms:BaseData:Warehouse:Entruster")) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        var links = warehouseEntrusterService.listByWarehouseId(warehouse.getWarehouseId()).stream()
                .collect(Collectors.toMap(WarehouseEntruster::getEntrusterId, Function.identity()));
        var submitted = new HashSet<String>();
        for (WarehouseEntrusterParam change : changes) {
            String entrusterId = change.getEntrusterId();
            if (!submitted.add(entrusterId)) {
                throw new BusinessException(ResultCode.DUPLICATE_ITEM, "同一仓库不可重复绑定委托人");
            }
            var current = links.get(entrusterId);
            boolean remove = Boolean.TRUE.equals(change.getRemoved());
            boolean create = change.getWarehouseEntrusterId() == null;
            if (create && (current != null || remove)) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "服务关系已存在或移除目标无效");
            }
            if (!create && (current == null || !change.getWarehouseEntrusterId().equals(current.getWarehouseEntrusterId())
                    || !current.getVersion().equals(change.getVersion()))) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT, "服务关系已变化，请刷新后重试");
            }
            var customer = customerService.getByIdForUpdate(entrusterId)
                    .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE));
            if (create || (!remove && change.getEnabled())) {
                dataAccessScope.requireEntruster(customer);
            } else {
                // 客户停用后仍允许有双方权限的用户终止原有服务。
                dataAccessScope.requireVisible(customer.getSysOrgCode(), customer.getCreateId());
            }
            boolean saved;
            if (create) {
                var link = warehouseEntrusterConvert.toEntity(change);
                link.setWarehouseId(warehouse.getWarehouseId());
                link.setSysOrgCode(warehouse.getSysOrgCode());
                saved = BaseDataUniqueKey.unique(link, warehouseEntrusterService::save);
            } else if (remove) {
                saved = warehouseEntrusterService.deleteById(current.getWarehouseEntrusterId());
            } else {
                warehouseEntrusterConvert.toEntity(change, current);
                saved = warehouseEntrusterService.updateById(current);
            }
            if (!saved) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "服务关系保存失败");
            }
        }
    }

    @Override
    public R<PageResult<BaseOption>> doOptions(BaseOptionQuery query) {
        return R.ok(warehouseService.listOptions(query));
    }
}
