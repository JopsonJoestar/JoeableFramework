package com.joeableframework.ecwms.modules.basedata.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.mapper.UnitMapper;
import com.joeableframework.ecwms.modules.basedata.service.IUnitService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Service
public class UnitService extends CrudService<UnitMapper, Unit> implements IUnitService {

    @Override
    public List<Unit> listForImport(boolean lock) {
        return list(Wrappers.<Unit>lambdaQuery().orderByAsc(Unit::getUnitCode).last(lock, "FOR UPDATE"));
    }

    @Override
    public PageResult<Unit> listPage(UnitPageQuery query) {
        return listPage(query, Wrappers.<Unit>lambdaQuery()
                .like(StrUtil.isNotBlank(query.getUnitCode()), Unit::getUnitCode, query.getUnitCode())
                .like(StrUtil.isNotBlank(query.getUnitName()), Unit::getUnitName, query.getUnitName())
                .like(StrUtil.isNotBlank(query.getUnitNameEn()), Unit::getUnitNameEn, query.getUnitNameEn())
                .eq(query.getUnitType() != null, Unit::getUnitType, query.getUnitType())
                .eq(query.getEnabled() != null, Unit::getEnabled, query.getEnabled())
                .ge(query.getCreatedFrom() != null, Unit::getCreateTime, query.getCreatedFrom())
                .le(query.getCreatedTo() != null, Unit::getCreateTime, query.getCreatedTo())
                .orderByAsc(Unit::getSortNo, Unit::getUnitCode));
    }

    @Override
    public boolean updateEnabledById(Unit unit, Boolean enabled) {
        return updateFieldsById(unit, fields -> fields.set(Unit::getEnabled, enabled));
    }

    @Override
    public List<Unit> listForCapacity(Collection<String> unitCodes) {
        return list(Wrappers.<Unit>lambdaQuery().eq(Unit::getEnabled, true)
                .and(fields -> fields.in(Unit::getUnitSymbol, List.of("m", "m²", "m³"))
                        .or(!unitCodes.isEmpty()).in(!unitCodes.isEmpty(), Unit::getUnitCode, unitCodes)));
    }

    @Override
    public Optional<Unit> getByIdForUpdate(String unitId) {
        return getOneOpt(Wrappers.<Unit>lambdaQuery().eq(Unit::getUnitId, unitId).last("FOR UPDATE"));
    }

    @Override
    public boolean existsUsageByUnitCode(String unitCode) {
        return getBaseMapper().existsUsageByUnitCode(unitCode);
    }

    @Override
    public boolean existsByBaseUnitId(String unitId) {
        return exists(Wrappers.<Unit>lambdaQuery().eq(Unit::getBaseUnitId, unitId));
    }

    @Override
    public PageResult<BaseOption> listOptions(BaseOptionQuery query) {
        var page = getBaseMapper().selectOptions(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }
}
