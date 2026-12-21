package com.joeableframework.ecwms.modules.basedata.facade.impl;

import cn.hutool.core.util.StrUtil;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.catalog.StandardDataValidator;
import com.joeableframework.ecwms.modules.basedata.convert.VehicleConvert;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehicleCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehicleDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehicleEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehiclePageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.VehicleUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.VehicleRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Vehicle;
import com.joeableframework.ecwms.modules.basedata.facade.IVehicleFacade;
import com.joeableframework.ecwms.modules.basedata.facade.support.BaseDataUniqueKey;
import com.joeableframework.ecwms.modules.basedata.facade.support.SensitiveFieldMasking;
import com.joeableframework.ecwms.modules.basedata.service.IVehicleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class VehicleFacade implements IVehicleFacade {

    private final IVehicleService vehicleService;
    private final VehicleConvert vehicleConvert;
    private final DataAccessScope dataAccessScope;
    private final StandardDataValidator standardDataValidator;
    private final AuditNameResolver auditNameResolver;

    @Override
    public PageResult<VehicleRow> doPageGrid(VehiclePageQuery query) {
        var page = vehicleService.listPage(query);
        var rows = page.getItems().stream().map(this::maskedRow).toList();
        auditNameResolver.fillAudit(rows);
        return new PageResult<>(rows, page.getTotal());
    }

    @Override
    public VehicleRow doGetById(String vehicleId) {
        var row = vehicleService.getOptById(vehicleId).map(this::maskedRow)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        auditNameResolver.fillAudit(List.of(row));
        return row;
    }

    @Override
    public String doIdentity(String vehicleId) {
        if (!dataAccessScope.hasPermission("Ecwms:BaseData:Vehicle:GetById")) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return vehicleService.getOptById(vehicleId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND))
                .getDriverIdCard();
    }

    private VehicleRow maskedRow(Vehicle vehicle) {
        VehicleRow row = vehicleConvert.toRow(vehicle);
        row.setDriverIdCard(SensitiveFieldMasking.mask(vehicle.getDriverIdCard()));
        return row;
    }

    @Override
    @Transactional
    public R<String> doCreate(VehicleCreateParam param) {
        var vehicle = vehicleConvert.toEntity(param);
        validateVehicle(vehicle);
        if (!BaseDataUniqueKey.unique(vehicle, vehicleService::save)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        return R.ok(vehicle.getVehicleId());
    }

    @Override
    @Transactional
    public R<String> doUpdateById(VehicleUpdateParam param) {
        var vehicle = requireVehicle(param.getVehicleId(), param.getVersion());
        vehicleConvert.toEntity(param, vehicle);
        vehicle.setDriverIdCard(SensitiveFieldMasking.merge(vehicle.getDriverIdCard(), param.getDriverIdCard(),
                dataAccessScope.hasPermission("Ecwms:BaseData:Vehicle:Identity")));
        validateVehicle(vehicle);
        if (!BaseDataUniqueKey.unique(vehicle, vehicleService::updateById)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(vehicle.getVehicleId());
    }

    private void validateVehicle(Vehicle vehicle) {
        if (StrUtil.contains(vehicle.getDriverIdCard(), '*')) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请录入完整证件号码");
        }
        if (vehicle.getVehicleWeight() != null && StrUtil.isBlank(vehicle.getWeightUnit())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "填写车辆重量时必须选择重量单位");
        }
        standardDataValidator.requireUnit(vehicle.getWeightUnit(), UnitTypeEnum.W);
        if (vehicleService.existsByVehicleNo(vehicle.getVehicleNo(), vehicle.getVehicleId())) {
            throw new BusinessException(ResultCode.DUPLICATE_RECORD, "车牌号码已存在");
        }
    }

    private Vehicle requireVehicle(String vehicleId, Long version) {
        Vehicle vehicle = vehicleService.getByIdForUpdate(vehicleId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        if (!Objects.equals(version, vehicle.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return vehicle;
    }

    @Override
    @Transactional
    public R<Boolean> doEnabledById(VehicleEnabledParam param) {
        var vehicle = requireVehicle(param.getVehicleId(), param.getVersion());
        if (!vehicleService.updateEnabledById(vehicle, param.getEnabled())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(param.getEnabled());
    }

    @Override
    @Transactional
    public R<Void> doDeleteById(VehicleDeleteParam param) {
        var vehicle = requireVehicle(param.getVehicleId(), param.getVersion());
        if (!vehicleService.deleteById(vehicle.getVehicleId())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    @Override
    public R<PageResult<BaseOption>> doOptions(BaseOptionQuery query) {
        return R.ok(vehicleService.listOptions(query));
    }
}
