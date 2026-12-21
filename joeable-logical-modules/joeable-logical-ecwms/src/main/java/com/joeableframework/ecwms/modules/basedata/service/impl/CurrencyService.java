package com.joeableframework.ecwms.modules.basedata.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CurrencyPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Currency;
import com.joeableframework.ecwms.modules.basedata.mapper.CurrencyMapper;
import com.joeableframework.ecwms.modules.basedata.service.ICurrencyService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CurrencyService extends CrudService<CurrencyMapper, Currency> implements ICurrencyService {

    @Override
    public List<Currency> listForImport(boolean lock) {
        return list(Wrappers.<Currency>lambdaQuery().orderByAsc(Currency::getCurrencyCode).last(lock, "FOR UPDATE"));
    }

    @Override
    public PageResult<Currency> listPage(CurrencyPageQuery query) {
        return listPage(query, Wrappers.<Currency>lambdaQuery()
                .like(StrUtil.isNotBlank(query.getCurrencyCode()), Currency::getCurrencyCode, query.getCurrencyCode())
                .like(StrUtil.isNotBlank(query.getCurrencyName()), Currency::getCurrencyName, query.getCurrencyName())
                .like(StrUtil.isNotBlank(query.getCurrencyNameEn()), Currency::getCurrencyNameEn, query.getCurrencyNameEn())
                .eq(query.getEnabled() != null, Currency::getEnabled, query.getEnabled())
                .ge(query.getCreatedFrom() != null, Currency::getCreateTime, query.getCreatedFrom())
                .le(query.getCreatedTo() != null, Currency::getCreateTime, query.getCreatedTo())
                .and(StrUtil.isNotBlank(query.getIso()), iso -> iso
                        .like(Currency::getIsoCode, query.getIso())
                        .or().like(Currency::getIsoNumeric, query.getIso()))
                .orderByAsc(Currency::getSortNo, Currency::getCurrencyCode));
    }

    @Override
    public boolean updateEnabledById(Currency currency, Boolean enabled) {
        return updateFieldsById(currency, fields -> fields.set(Currency::getEnabled, enabled));
    }

    @Override
    public PageResult<BaseOption> listOptions(BaseOptionQuery query) {
        var page = getBaseMapper().selectOptions(Page.of(query.getPage(), query.getPageSize()), query);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }
}
