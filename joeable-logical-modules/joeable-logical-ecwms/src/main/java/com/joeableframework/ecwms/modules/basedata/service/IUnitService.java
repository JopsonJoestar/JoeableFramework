package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.UnitPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface IUnitService extends ICrudService<Unit> {

    List<Unit> listForImport(boolean lock);

    PageResult<Unit> listPage(UnitPageQuery query);

    boolean updateEnabledById(Unit unit, Boolean enabled);

    List<Unit> listForCapacity(Collection<String> unitCodes);

    Optional<Unit> getByIdForUpdate(String unitId);

    boolean existsUsageByUnitCode(String unitCode);

    boolean existsByBaseUnitId(String unitId);

    PageResult<BaseOption> listOptions(BaseOptionQuery query);
}
