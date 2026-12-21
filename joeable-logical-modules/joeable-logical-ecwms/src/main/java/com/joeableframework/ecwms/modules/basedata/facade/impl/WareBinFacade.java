package com.joeableframework.ecwms.modules.basedata.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.catalog.StandardDataValidator;
import com.joeableframework.ecwms.modules.basedata.convert.WareBinConvert;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinBatchCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinBatchUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinCapacityQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.WareBinUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.WareBinCapacityResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.WareBinRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareZone;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.facade.IWareBinFacade;
import com.joeableframework.ecwms.modules.basedata.facade.support.BaseDataUniqueKey;
import com.joeableframework.ecwms.modules.basedata.facade.support.WareBinCapacityCalculator;
import com.joeableframework.ecwms.modules.basedata.service.IUnitService;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.basedata.service.IWareZoneService;
import lombok.RequiredArgsConstructor;
import org.apache.ibatis.executor.BatchResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class WareBinFacade implements IWareBinFacade {

    private final IWareBinService wareBinService;
    private final IWareZoneService wareZoneService;
    private final IUnitService unitService;
    private final WareBinConvert wareBinConvert;
    private final DataAccessScope dataAccessScope;
    private final AuditNameResolver auditNameResolver;
    private final StandardDataValidator standardDataValidator;

    @Override
    public R<PageResult<WareBinRow>> doPageGrid(WareBinPageQuery query) {
        dataAccessScope.visibleWarehouse(query.getWarehouseId());
        var page = wareBinService.listPage(query);
        var rows = page.getItems().stream().map(wareBinConvert::toRow).toList();
        var zoneIds = rows.stream().map(WareBinRow::getWareZoneId).distinct().toList();
        var names = wareZoneService.listByIds(zoneIds).stream()
                .filter(zone -> query.getWarehouseId().equals(zone.getWarehouseId()))
                .collect(Collectors.toMap(WareZone::getWareZoneId, WareZone::getWareZoneName));
        rows.forEach(row -> row.setWareZoneName(names.get(row.getWareZoneId())));
        auditNameResolver.fillAudit(rows);
        return R.ok(new PageResult<>(rows, page.getTotal()));
    }

    @Override
    public R<WareBinRow> doGetById(String wareBinId) {
        WareBinRow row = wareBinConvert.toRow(requireBin(wareBinId));
        wareZoneService.getOptById(row.getWareZoneId())
                .filter(zone -> row.getWarehouseId().equals(zone.getWarehouseId()))
                .ifPresent(zone -> row.setWareZoneName(zone.getWareZoneName()));
        auditNameResolver.fillAudit(List.of(row));
        return R.ok(row);
    }

    @Override
    public R<WareBinCapacityResult> doCapacity(WareBinCapacityQuery query) {
        var codes = Stream.of(query.getSizeUnit(), query.getAreaUnit(), query.getVolumeUnit())
                .filter(Objects::nonNull).toList();
        if (query.getSizeUnit() == null || query.getWareBinLength() == null || query.getWareBinWidth() == null) {
            return R.ok(new WareBinCapacityResult());
        }
        return R.ok(WareBinCapacityCalculator.calculate(query, unitService.listForCapacity(codes)));
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doCreate(WareBinCreateParam param) {
        var warehouse = dataAccessScope.visibleWarehouse(param.getWarehouseId());
        var bin = wareBinConvert.toEntity(param);
        validateBins(warehouse, List.of(bin), null);
        return BaseDataUniqueKey.unique(bin, wareBinService::save) ? R.ok(bin.getWareBinId()) : R.fail(ResultCode.DATA_WRITE_FAILED);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Integer> doBatchCreate(WareBinBatchCreateParam param) {
        Warehouse warehouse = dataAccessScope.visibleWarehouse(param.getWarehouseId());
        for (var item : param.getItems()) {
            if (Stream.of(item.getWareBinRow(), item.getWareBinColumn(), item.getWareBinLayer())
                    .anyMatch(value -> value == null || value < 1 || value > 99)) {
                return R.fail(ResultCode.INVALID_ARGUMENT, "批量库位的排、列、层须在 01 至 99 之间");
            }
            if (item.getPutOrder() == null || item.getPickOrder() == null) {
                return R.fail(ResultCode.INVALID_ARGUMENT, "批量库位须填写上架和拣货次序");
            }
        }
        var bins = param.getItems().stream().map(wareBinConvert::toEntity).toList();
        validateBins(warehouse, bins, null);
        if (!BaseDataUniqueKey.unique(WareBin.class, () -> wareBinService.saveBatch(bins))) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "库位未全部保存");
        }
        return R.ok(bins.size());
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<String> doUpdateById(WareBinUpdateParam param) {
        var bin = getVisibleBin(param.getWareBinId());
        if (!param.getVersion().equals(bin.getVersion())) {
            return R.fail(ResultCode.VERSION_CONFLICT);
        }
        if (!param.getWarehouseId().equals(bin.getWarehouseId()) || !param.getWareBinCode().equals(bin.getWareBinCode())) {
            return R.fail(ResultCode.IMMUTABLE_FIELD, "库位编码和仓库创建后不可修改");
        }
        var warehouse = dataAccessScope.visibleWarehouse(bin.getWarehouseId());
        String oldZoneId = bin.getWareZoneId();
        wareBinConvert.toEntity(param, bin);
        validateBins(warehouse, List.of(bin), oldZoneId);
        return BaseDataUniqueKey.unique(bin, wareBinService::updateById) ? R.ok(bin.getWareBinId()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional
    public R<Integer> doBatchUpdate(WareBinBatchUpdateParam param) {
        if (param.getEnabled() != null && !dataAccessScope.hasPermission("Ecwms:BaseData:WareBin:Enabled")) {
            return R.fail(ResultCode.FORBIDDEN, "批量变更启用状态需要库位启停权限");
        }
        dataAccessScope.visibleWarehouse(param.getWarehouseId());
        var dimensions = Stream.of(param.getWareBinLength(), param.getWareBinWidth(),
                param.getWareBinHeight(), param.getSizeUnit()).filter(Objects::nonNull).count();
        if (dimensions != 0 && dimensions != 4) {
            return R.fail(ResultCode.INVALID_ARGUMENT, "批量修改尺寸时必须同时填写长、宽、高和尺寸单位");
        }
        if (dimensions == 0 && Stream.of(param.getWareBinType(), param.getEnabled(), param.getMaxQty(),
                param.getMaxWeight(), param.getMaxPalletQty(), param.getMaxVolume(), param.getMaxArea(),
                param.getQtyUnit(), param.getWeightUnit(), param.getVolumeUnit(), param.getAreaUnit()).allMatch(Objects::isNull)) {
            return R.fail(ResultCode.INVALID_ARGUMENT, "请指定要修改的字段");
        }
        var versions = new HashMap<String, Long>();
        for (var item : param.getItems()) {
            if (versions.put(item.getWareBinId(), item.getVersion()) != null) {
                return R.fail(ResultCode.DUPLICATE_ITEM, "库位选择重复");
            }
        }
        var bins = wareBinService.listByIds(versions.keySet());
        if (bins.size() != versions.size()) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND, "部分库位不存在");
        }
        for (WareBin bin : bins) {
            dataAccessScope.requireVisible(bin.getSysOrgCode(), bin.getCreateId());
            if (!param.getWarehouseId().equals(bin.getWarehouseId())) {
                return R.fail(ResultCode.INVALID_REFERENCE, "只能批量修改同一仓库内的库位");
            }
            if (!versions.get(bin.getWareBinId()).equals(bin.getVersion())) {
                return R.fail(ResultCode.VERSION_CONFLICT, "库位 " + bin.getWareBinCode() + " 已变化，请重新选择");
            }
            wareBinConvert.applyChanges(param, bin);
        }
        validateUnits(bins);
        // 不能仅检查批处理返回的布尔值，乐观锁冲突会表现为单行影响数为 0。
        int updated = 0;
        for (BatchResult result : wareBinService.updateBatchResultsById(bins)) {
            if (result.getUpdateCounts().length != result.getParameterObjects().size()) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
            }
            for (int count : result.getUpdateCounts()) {
                if (count != 1) {
                    throw new BusinessException(count == 0 ? ResultCode.VERSION_CONFLICT : ResultCode.DATA_WRITE_FAILED);
                }
                updated++;
            }
        }
        if (updated != bins.size()) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        return R.ok(updated);
    }

    @Override
    @Transactional
    public R<Boolean> doEnabledById(WareBinEnabledParam param) {
        var bin = requireBin(param.getWareBinId());
        return param.getVersion().equals(bin.getVersion()) && wareBinService.updateEnabledById(bin, param.getEnabled())
                ? R.ok(param.getEnabled()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Void> doDeleteById(WareBinDeleteParam param) {
        var bin = requireBin(param.getWareBinId());
        if (!param.getVersion().equals(bin.getVersion())) {
            return R.fail(ResultCode.VERSION_CONFLICT);
        }
        if (wareBinService.existsLocinOrStockReference(bin.getWareBinId())) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "库位已有收货、上架或库存记录");
        }
        return wareBinService.deleteById(bin.getWareBinId()) ? R.ok() : R.fail(ResultCode.RESOURCE_NOT_FOUND);
    }


    private WareBin requireBin(String wareBinId) {
        var bin = getVisibleBin(wareBinId);
        dataAccessScope.visibleWarehouse(bin.getWarehouseId());
        return bin;
    }

    private WareBin getVisibleBin(String wareBinId) {
        var bin = wareBinService.getOptById(wareBinId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        dataAccessScope.requireVisible(bin.getSysOrgCode(), bin.getCreateId());
        return bin;
    }

    private void validateBins(Warehouse warehouse, List<WareBin> bins, String oldZoneId) {
        String warehouseId = warehouse.getWarehouseId();
        var zoneIds = bins.stream().map(WareBin::getWareZoneId).collect(Collectors.toSet());
        var zones = wareZoneService.listByIds(zoneIds);
        if (zones.size() != zoneIds.size()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "库区不存在");
        }
        for (WareZone zone : zones) {
            dataAccessScope.requireVisible(zone.getSysOrgCode(), zone.getCreateId());
            if (!warehouseId.equals(zone.getWarehouseId())) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "库区不属于当前仓库");
            }
            if (!zone.getWareZoneId().equals(oldZoneId)
                    && (!Boolean.TRUE.equals(zone.getEnabled()) || !Boolean.TRUE.equals(warehouse.getEnabled()))) {
                throw new BusinessException(ResultCode.RESOURCE_DISABLED, "仓库或库区已停用");
            }
        }
        var codes = new HashSet<String>();
        var barcodes = new HashSet<String>();
        for (WareBin bin : bins) {
            if (!warehouseId.equals(bin.getWarehouseId())) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "库位必须属于同一仓库");
            }
            bin.setSysOrgCode(warehouse.getSysOrgCode());
            if (!codes.add(bin.getWareBinCode())) {
                throw new BusinessException(ResultCode.DUPLICATE_ITEM, "库位编码重复：" + bin.getWareBinCode());
            }
            if (bin.getWareBinBarcode() != null && !barcodes.add(bin.getWareBinBarcode())) {
                throw new BusinessException(ResultCode.DUPLICATE_ITEM, "库位条码重复：" + bin.getWareBinBarcode());
            }
        }
        String excludedId = oldZoneId == null ? null : bins.getFirst().getWareBinId();
        var conflicts = wareBinService.listConflicts(warehouseId, codes, barcodes, excludedId);
        if (!conflicts.isEmpty()) {
            var conflict = conflicts.getFirst();
            String message = codes.contains(conflict.getWareBinCode())
                    ? "库位编码已存在：" + conflict.getWareBinCode() : "库位条码已存在：" + conflict.getWareBinBarcode();
            throw new BusinessException(ResultCode.DUPLICATE_RECORD, message);
        }
        validateUnits(bins);
    }

    private void validateUnits(List<WareBin> bins) {
        // 同一批次相同的单位只验证一次，不随库位数量重复读库。
        Map<String, UnitTypeEnum> units = new HashMap<>();
        for (var bin : bins) {
            boolean hasSize = bin.getWareBinLength() != null || bin.getWareBinWidth() != null || bin.getWareBinHeight() != null;
            collectUnit(units, bin.getSizeUnit(), UnitTypeEnum.L, hasSize);
            collectUnit(units, bin.getAreaUnit(), UnitTypeEnum.A, bin.getMaxArea() != null && bin.getMaxArea().signum() != 0);
            collectUnit(units, bin.getVolumeUnit(), UnitTypeEnum.V, bin.getMaxVolume() != null && bin.getMaxVolume().signum() != 0);
            collectUnit(units, bin.getWeightUnit(), UnitTypeEnum.W, bin.getMaxWeight() != null && bin.getMaxWeight().signum() != 0);
            collectUnit(units, bin.getQtyUnit(), UnitTypeEnum.Q, bin.getMaxQty() != null && bin.getMaxQty().signum() != 0);
        }
        units.forEach(standardDataValidator::requireUnit);
    }

    private static void collectUnit(Map<String, UnitTypeEnum> units, String code, UnitTypeEnum type, boolean required) {
        if (code == null) {
            if (required) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请同时填写对应的" + type.getLabel() + "单位");
            }
            return;
        }
        UnitTypeEnum previous = units.putIfAbsent(code, type);
        if (previous != null && previous != type) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "同一计量单位不能用于不同的物理量");
        }
    }

    @Override
    public R<PageResult<BaseOption>> doOptions(BaseOptionQuery query) {
        return R.ok(wareBinService.listOptions(query));
    }
}
