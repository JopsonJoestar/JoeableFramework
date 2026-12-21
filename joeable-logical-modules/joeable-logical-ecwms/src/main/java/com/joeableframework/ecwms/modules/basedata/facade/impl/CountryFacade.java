package com.joeableframework.ecwms.modules.basedata.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.convert.CountryConvert;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CountryCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CountryEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CountryPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CountryUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.StandardImportParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.CountryRow;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportPreview;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportResult;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Country;
import com.joeableframework.ecwms.modules.basedata.facade.ICountryFacade;
import com.joeableframework.ecwms.modules.basedata.facade.support.BaseDataUniqueKey;
import com.joeableframework.ecwms.modules.basedata.facade.support.StandardDataImporter;
import com.joeableframework.ecwms.modules.basedata.service.ICountryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CountryFacade implements ICountryFacade {

    private final ICountryService countryService;
    private final CountryConvert countryConvert;
    private final AuditNameResolver auditNameResolver;
    private final StandardDataImporter standardDataImporter;

    @Override
    public R<PageResult<CountryRow>> doPageGrid(CountryPageQuery query) {
        var page = countryService.listPage(query);
        var rows = page.getItems().stream().map(countryConvert::toRow).toList();
        auditNameResolver.fillAudit(rows);
        return R.ok(new PageResult<>(rows, page.getTotal()));
    }

    @Override
    public R<CountryRow> doGetById(String countryId) {
        var row = countryConvert.toRow(countryService.getOptById(countryId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND)));
        auditNameResolver.fillAudit(List.of(row));
        return R.ok(row);
    }

    @Override
    @Transactional
    public R<String> doCreate(CountryCreateParam param) {
        var country = countryConvert.toEntity(param);
        if (!BaseDataUniqueKey.unique(country, countryService::save)) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT);
        }
        return R.ok(country.getCountryId());
    }

    @Override
    @Transactional
    public R<String> doUpdateById(CountryUpdateParam param) {
        var country = requireCurrent(param.getCountryId(), param.getVersion());
        if (!country.getCountryCode().equals(param.getCountryCode())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "海关代码保存后不可修改");
        }
        countryConvert.toEntity(param, country);
        if (!countryService.updateById(country)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(country.getCountryId());
    }

    @Override
    @Transactional
    public R<Boolean> doEnabledById(CountryEnabledParam param) {
        var country = requireCurrent(param.getCountryId(), param.getVersion());
        if (!countryService.updateEnabledById(country, param.getEnabled())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(param.getEnabled());
    }

    private Country requireCurrent(String id, Long version) {
        var record = countryService.getOptById(id)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        if (!version.equals(record.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return record;
    }

    @Override
    public R<PageResult<BaseOption>> doOptions(BaseOptionQuery query) {
        return R.ok(countryService.listOptions(query));
    }

    @Override
    public R<StandardImportPreview> doImportPreview() {
        return R.ok(compareCatalog(false).getPreview());
    }

    @Override
    @Transactional
    public R<StandardImportResult> doImport(StandardImportParam param) {
        return R.ok(compareCatalog(true).apply(param, "Ecwms:BaseData:Country:UpdateById",
                countryService, countryConvert::toEntity, countryConvert::toEntity));
    }

    private StandardDataImporter.Plan<Country, CountryCreateParam> compareCatalog(boolean lock) {
        return standardDataImporter.compare("country", CountryCreateParam.class, countryService.listForImport(lock),
                Country::getCountryCode, Country::getCountryId);
    }
}
