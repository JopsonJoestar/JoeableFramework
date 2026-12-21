package com.joeableframework.ecwms.modules.basedata.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import com.joeableframework.ecwms.modules.basedata.catalog.StandardDataValidator;
import com.joeableframework.ecwms.modules.basedata.convert.UnitConvert;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.StandardImportParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitConvertParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportPreview;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.UnitRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.facade.IUnitFacade;
import com.joeableframework.ecwms.modules.basedata.facade.support.BaseDataUniqueKey;
import com.joeableframework.ecwms.modules.basedata.facade.support.StandardDataImporter;
import com.joeableframework.ecwms.modules.basedata.service.IUnitService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumSet;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UnitFacade implements IUnitFacade {

    private final IUnitService unitService;
    private final UnitConvert unitConvert;
    private final StandardDataValidator standardDataValidator;
    private final AuditNameResolver auditNameResolver;
    private final StandardDataImporter standardDataImporter;

    @Override
    public R<PageResult<UnitRow>> doPageGrid(UnitPageQuery query) {
        var page = unitService.listPage(query);
        var rows = page.getItems().stream().map(unitConvert::toRow).toList();
        auditNameResolver.fillAudit(rows);
        return R.ok(new PageResult<>(rows, page.getTotal()));
    }

    @Override
    public R<UnitRow> doGetById(String unitId) {
        var row = unitConvert.toRow(unitService.getOptById(unitId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND)));
        auditNameResolver.fillAudit(List.of(row));
        return R.ok(row);
    }

    @Override
    @Transactional
    public R<String> doCreate(UnitCreateParam param) {
        var unit = unitConvert.toEntity(param);
        validateConversion(unit);
        if (!BaseDataUniqueKey.unique(unit, unitService::save)) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT);
        }
        return R.ok(unit.getUnitId());
    }

    @Override
    @Transactional
    public R<String> doUpdateById(UnitUpdateParam param) {
        var unit = requireCurrent(param.getUnitId(), param.getVersion());
        if (!unit.getUnitCode().equals(param.getUnitCode())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "海关代码保存后不可修改");
        }
        if (unit.getUnitType() != param.getUnitType() && (unitService.existsByBaseUnitId(unit.getUnitId())
                || unitService.existsUsageByUnitCode(unit.getUnitCode()))) {
            throw new BusinessException(ResultCode.RELATED_DATA_EXISTS, "单位已用于换算或业务资料，不能更改类型");
        }
        unitConvert.toEntity(param, unit);
        validateConversion(unit);
        if (!unitService.updateById(unit)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(unit.getUnitId());
    }

    @Override
    @Transactional
    public R<Boolean> doEnabledById(UnitEnabledParam param) {
        var unit = requireCurrent(param.getUnitId(), param.getVersion());
        unit.setEnabled(param.getEnabled());
        validateConversion(unit);
        if (!unitService.updateEnabledById(unit, param.getEnabled())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(param.getEnabled());
    }

    private Unit requireCurrent(String id, Long version) {
        var record = unitService.getByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        if (!version.equals(record.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return record;
    }

    private void validateConversion(Unit unit) {
        var baseId = unit.getBaseUnitId();
        var rate = unit.getConversionRate();
        if ((baseId != null || rate != null) && !EnumSet.of(UnitTypeEnum.W, UnitTypeEnum.A,
                UnitTypeEnum.V, UnitTypeEnum.L).contains(unit.getUnitType())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "仅重量、面积、体积和长度支持固定换算");
        }
        if (unit.getUnitId() != null && (!isBase(unit) || !unit.getEnabled())
                && unitService.existsByBaseUnitId(unit.getUnitId())) {
            throw new BusinessException(ResultCode.RELATED_DATA_EXISTS, "仍有单位引用该基准，不能停用或改变其换算关系");
        }
        if (baseId == null) {
            if (rate != null && !isBase(unit)) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "基准单位系数应为 1，无固定换算时请留空");
            }
            return;
        }
        if (rate == null || rate.signum() <= 0 || baseId.equals(unit.getUnitId())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择其他基准单位并填写正数换算系数");
        }
        // 锁定同一基准，避免与基准停用或变为从属单位并发。
        unitService.getByIdForUpdate(baseId)
                .filter(base -> base.getUnitType() == unit.getUnitType() && isBase(base))
                .filter(base -> Boolean.TRUE.equals(base.getEnabled()))
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择同类型的有效基准单位"));
    }

    private static boolean isBase(Unit unit) {
        return unit.getBaseUnitId() == null && unit.getConversionRate() != null
                && unit.getConversionRate().compareTo(BigDecimal.ONE) == 0;
    }

    @Override
    @Transactional(readOnly = true)
    public R<String> doConvert(UnitConvertParam param) {
        var source = standardDataValidator.unit(param.getSourceCode());
        var target = standardDataValidator.unit(param.getTargetCode());
        return R.ok(convert(source, target, param.getQuantity()).stripTrailingZeros().toPlainString());
    }

    static BigDecimal convert(Unit source, Unit target, BigDecimal quantity) {
        var sourceBase = isBase(source) ? source.getUnitId() : source.getBaseUnitId();
        var targetBase = isBase(target) ? target.getUnitId() : target.getBaseUnitId();
        if (source.getUnitType() != target.getUnitType() || sourceBase == null || !sourceBase.equals(targetBase)
                || source.getConversionRate() == null || target.getConversionRate() == null) {
            throw new BusinessException(ResultCode.BUSINESS_RULE_VIOLATION, "两种单位未建立相同的基准换算关系");
        }
        return quantity.multiply(source.getConversionRate())
                .divide(target.getConversionRate(), target.getDecimalPlaces(), RoundingMode.HALF_UP);
    }

    @Override
    public R<PageResult<BaseOption>> doOptions(BaseOptionQuery query) {
        return R.ok(unitService.listOptions(query));
    }

    @Override
    public R<StandardImportPreview> doImportPreview() {
        return R.ok(compareCatalog(false).getPreview());
    }

    @Override
    @Transactional
    public R<StandardImportResult> doImport(StandardImportParam param) {
        return R.ok(compareCatalog(true).apply(param, "Ecwms:BaseData:Unit:UpdateById",
                unitService, unitConvert::toEntity, unitConvert::toEntity));
    }

    private StandardDataImporter.Plan<Unit, UnitCreateParam> compareCatalog(boolean lock) {
        return standardDataImporter.compare("unit", UnitCreateParam.class, unitService.listForImport(lock),
                Unit::getUnitCode, Unit::getUnitId);
    }
}
