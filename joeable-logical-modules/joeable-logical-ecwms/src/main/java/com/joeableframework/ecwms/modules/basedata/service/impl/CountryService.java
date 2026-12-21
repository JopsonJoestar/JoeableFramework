package com.joeableframework.ecwms.modules.basedata.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CountryPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Country;
import com.joeableframework.ecwms.modules.basedata.mapper.CountryMapper;
import com.joeableframework.ecwms.modules.basedata.service.ICountryService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CountryService extends CrudService<CountryMapper, Country> implements ICountryService {

    @Override
    public List<Country> listForImport(boolean lock) {
        return list(Wrappers.<Country>lambdaQuery().orderByAsc(Country::getCountryCode).last(lock, "FOR UPDATE"));
    }

    @Override
    public PageResult<Country> listPage(CountryPageQuery query) {
        return listPage(query, Wrappers.<Country>lambdaQuery()
                .like(StrUtil.isNotBlank(query.getCountryCode()), Country::getCountryCode, query.getCountryCode())
                .like(StrUtil.isNotBlank(query.getCountryName()), Country::getCountryName, query.getCountryName())
                .like(StrUtil.isNotBlank(query.getCountryNameEn()), Country::getCountryNameEn, query.getCountryNameEn())
                .like(StrUtil.isNotBlank(query.getHelpCode()), Country::getHelpCode, query.getHelpCode())
                .eq(query.getEnabled() != null, Country::getEnabled, query.getEnabled())
                .ge(query.getCreatedFrom() != null, Country::getCreateTime, query.getCreatedFrom())
                .le(query.getCreatedTo() != null, Country::getCreateTime, query.getCreatedTo())
                .and(StrUtil.isNotBlank(query.getIso()), iso -> iso
                        .like(Country::getIsoAlpha2, query.getIso())
                        .or().like(Country::getIsoAlpha3, query.getIso())
                        .or().like(Country::getIsoNumeric, query.getIso()))
                .orderByAsc(Country::getSortNo, Country::getCountryCode));
    }

    @Override
    public boolean updateEnabledById(Country country, Boolean enabled) {
        return updateFieldsById(country, fields -> fields.set(Country::getEnabled, enabled));
    }

    @Override
    public PageResult<BaseOption> listOptions(BaseOptionQuery query) {
        var page = getBaseMapper().selectOptions(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }
}
