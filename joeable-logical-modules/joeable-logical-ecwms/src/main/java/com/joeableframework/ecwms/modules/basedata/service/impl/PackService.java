package com.joeableframework.ecwms.modules.basedata.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;
import com.joeableframework.ecwms.modules.basedata.mapper.PackMapper;
import com.joeableframework.ecwms.modules.basedata.service.IPackService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.List;

@Service
public class PackService extends CrudService<PackMapper, Pack> implements IPackService {

    @Override
    public boolean existsLocinOrStockReference(String packId) {
        return getBaseMapper().existsLocinOrStockReference(packId);
    }

    @Override
    public PageResult<Pack> listPage(PackPageQuery query) {
        return listPage(query, Wrappers.<Pack>lambdaQuery()
                .like(StringUtils.hasText(query.getPackName()), Pack::getPackName, query.getPackName())
                .eq(StringUtils.hasText(query.getMainUnit()), Pack::getMainUnit, query.getMainUnit())
                .eq(query.getEnabled() != null, Pack::getEnabled, query.getEnabled())
                .orderByAsc(Pack::getPackName, Pack::getPackId));
    }

    @Override
    public List<Pack> listByIdsForUpdate(Collection<String> packIds) {
        // 关联商品和修改包装不能同时改变主单位、层级和启用状态。
        return list(Wrappers.<Pack>lambdaQuery().in(Pack::getPackId, packIds)
                .orderByAsc(Pack::getPackId).last("FOR UPDATE"));
    }

    @Override
    public boolean updateEnabledById(Pack entity, Boolean enabled) {
        return updateFieldsById(entity, fields -> fields.set(Pack::getEnabled, enabled));
    }

    @Override
    public boolean deleteByIdAndVersion(Pack entity) {
        return delete(Wrappers.<Pack>lambdaQuery().eq(Pack::getPackId, entity.getPackId())
                .eq(Pack::getVersion, entity.getVersion()));
    }

    @Override
    public PageResult<BaseOption> listOptions(BaseOptionQuery query) {
        var page = getBaseMapper().selectOptions(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }
}
