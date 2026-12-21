package com.joeableframework.ecwms.modules.basedata.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.convert.WareZoneConvert;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZoneCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZoneDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZoneEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZonePageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareZoneUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.WareZoneRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareZone;
import com.joeableframework.ecwms.modules.basedata.facade.IWareZoneFacade;
import com.joeableframework.ecwms.modules.basedata.facade.support.BaseDataUniqueKey;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.basedata.service.IWareZoneService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WareZoneFacade implements IWareZoneFacade {

    private final IWareZoneService wareZoneService;
    private final IWareBinService wareBinService;
    private final WareZoneConvert wareZoneConvert;
    private final DataAccessScope dataAccessScope;
    private final AuditNameResolver auditNameResolver;

    @Override
    public R<PageResult<WareZoneRow>> doPageGrid(WareZonePageQuery query) {
        dataAccessScope.visibleWarehouse(query.getWarehouseId());
        var page = wareZoneService.listPage(query);
        var rows = page.getItems().stream().map(wareZoneConvert::toRow).toList();
        auditNameResolver.fillAudit(rows);
        return R.ok(new PageResult<>(rows, page.getTotal()));
    }

    @Override
    public R<WareZoneRow> doGetById(String wareZoneId) {
        var row = wareZoneConvert.toRow(requireWareZone(wareZoneId));
        auditNameResolver.fillAudit(List.of(row));
        return R.ok(row);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doCreate(WareZoneCreateParam param) {
        var warehouse = dataAccessScope.requireWarehouse(param.getWarehouseId());
        if (wareZoneService.existsByWarehouseIdAndWareZoneCode(param.getWarehouseId(), param.getWareZoneCode())) {
            return R.fail(ResultCode.DUPLICATE_RECORD, "仓库内库区编码已存在");
        }
        var zone = wareZoneConvert.toEntity(param);
        zone.setSysOrgCode(warehouse.getSysOrgCode());
        return BaseDataUniqueKey.unique(zone, wareZoneService::save) ? R.ok(zone.getWareZoneId()) : R.fail(ResultCode.DATA_WRITE_FAILED);
    }

    @Override
    @Transactional
    public R<String> doUpdateById(WareZoneUpdateParam param) {
        var zone = requireWareZone(param.getWareZoneId());
        if (!param.getVersion().equals(zone.getVersion())) {
            return R.fail(ResultCode.VERSION_CONFLICT);
        }
        if (!zone.getWarehouseId().equals(param.getWarehouseId()) || !zone.getWareZoneCode().equals(param.getWareZoneCode())) {
            return R.fail(ResultCode.IMMUTABLE_FIELD, "库区编码和仓库创建后不可修改");
        }
        wareZoneConvert.toEntity(param, zone);
        return wareZoneService.updateById(zone) ? R.ok(zone.getWareZoneId()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional
    public R<Boolean> doEnabledById(WareZoneEnabledParam param) {
        WareZone zone = requireWareZone(param.getWareZoneId());
        return param.getVersion().equals(zone.getVersion()) && wareZoneService.updateEnabledById(zone, param.getEnabled())
                ? R.ok(param.getEnabled()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Void> doDeleteById(WareZoneDeleteParam param) {
        var zone = requireWareZone(param.getWareZoneId());
        if (!param.getVersion().equals(zone.getVersion())) {
            return R.fail(ResultCode.VERSION_CONFLICT);
        }
        if (wareBinService.existsByWareZoneId(zone.getWareZoneId())) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "请先移除库区下的库位");
        }
        return wareZoneService.deleteById(zone.getWareZoneId()) ? R.ok() : R.fail(ResultCode.RESOURCE_NOT_FOUND);
    }


    private WareZone requireWareZone(String wareZoneId) {
        WareZone zone = wareZoneService.getOptById(wareZoneId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        dataAccessScope.requireVisible(zone.getSysOrgCode(), zone.getCreateId());
        dataAccessScope.visibleWarehouse(zone.getWarehouseId());
        return zone;
    }

    @Override
    public R<PageResult<BaseOption>> doOptions(BaseOptionQuery query) {
        return R.ok(wareZoneService.listOptions(query));
    }
}
