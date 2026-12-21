package com.joeableframework.ecwms.modules.locner.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.common.number.DocumentNumberGenerator;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.FrozenPageQuery;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerFrozen;
import com.joeableframework.ecwms.modules.locner.mapper.LocnerFrozenMapper;
import com.joeableframework.ecwms.modules.locner.service.ILocnerFrozenService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class LocnerFrozenService extends CrudService<LocnerFrozenMapper, LocnerFrozen> implements ILocnerFrozenService {

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<LocnerFrozen> listPage(FrozenPageQuery query) {
        var filter = Wrappers.<LocnerFrozen>lambdaQuery()
                .eq(query.getWarehouseId() != null, LocnerFrozen::getWarehouseId, query.getWarehouseId())
                .like(StrUtil.isNotBlank(query.getKeyword()), LocnerFrozen::getLocnerFrozenNo, query.getKeyword())
                .eq(query.getLocnerFrozenStatus() != null, LocnerFrozen::getLocnerFrozenStatus, query.getLocnerFrozenStatus())
                .orderByDesc(LocnerFrozen::getCreateTime, LocnerFrozen::getLocnerFrozenId);
        return listPage(query, filter);
    }

    @Override
    public String getNextNumber(String warehouseCode, String timeZone) {
        return DocumentNumberGenerator.next("FZ", warehouseCode, timeZone, getBaseMapper()::selectLastNumber);
    }
}
