package com.joeableframework.ecwms.modules.basedata.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.convert.CurrencyConvert;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CurrencyCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CurrencyEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CurrencyPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CurrencyUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.StandardImportParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.CurrencyRow;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportPreview;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportResult;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Currency;
import com.joeableframework.ecwms.modules.basedata.facade.ICurrencyFacade;
import com.joeableframework.ecwms.modules.basedata.facade.support.BaseDataUniqueKey;
import com.joeableframework.ecwms.modules.basedata.facade.support.StandardDataImporter;
import com.joeableframework.ecwms.modules.basedata.service.ICurrencyService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CurrencyFacade implements ICurrencyFacade {

    private final ICurrencyService currencyService;
    private final CurrencyConvert currencyConvert;
    private final AuditNameResolver auditNameResolver;
    private final StandardDataImporter standardDataImporter;

    @Override
    public R<PageResult<CurrencyRow>> doPageGrid(CurrencyPageQuery query) {
        var page = currencyService.listPage(query);
        var rows = page.getItems().stream().map(currencyConvert::toRow).toList();
        auditNameResolver.fillAudit(rows);
        return R.ok(new PageResult<>(rows, page.getTotal()));
    }

    @Override
    public R<CurrencyRow> doGetById(String currencyId) {
        var row = currencyConvert.toRow(currencyService.getOptById(currencyId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND)));
        auditNameResolver.fillAudit(List.of(row));
        return R.ok(row);
    }

    @Override
    @Transactional
    public R<String> doCreate(CurrencyCreateParam param) {
        var currency = currencyConvert.toEntity(param);
        if (!BaseDataUniqueKey.unique(currency, currencyService::save)) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT);
        }
        return R.ok(currency.getCurrencyId());
    }

    @Override
    @Transactional
    public R<String> doUpdateById(CurrencyUpdateParam param) {
        var currency = requireCurrent(param.getCurrencyId(), param.getVersion());
        if (!currency.getCurrencyCode().equals(param.getCurrencyCode())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "海关代码保存后不可修改");
        }
        currencyConvert.toEntity(param, currency);
        if (!currencyService.updateById(currency)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(currency.getCurrencyId());
    }

    @Override
    @Transactional
    public R<Boolean> doEnabledById(CurrencyEnabledParam param) {
        var currency = requireCurrent(param.getCurrencyId(), param.getVersion());
        if (!currencyService.updateEnabledById(currency, param.getEnabled())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(param.getEnabled());
    }

    private Currency requireCurrent(String id, Long version) {
        var record = currencyService.getOptById(id)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        if (!version.equals(record.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return record;
    }

    @Override
    public R<PageResult<BaseOption>> doOptions(BaseOptionQuery query) {
        return R.ok(currencyService.listOptions(query));
    }

    @Override
    public R<StandardImportPreview> doImportPreview() {
        return R.ok(compareCatalog(false).getPreview());
    }

    @Override
    @Transactional
    public R<StandardImportResult> doImport(StandardImportParam param) {
        return R.ok(compareCatalog(true).apply(param, "Ecwms:BaseData:Currency:UpdateById",
                currencyService, currencyConvert::toEntity, currencyConvert::toEntity));
    }

    private StandardDataImporter.Plan<Currency, CurrencyCreateParam> compareCatalog(boolean lock) {
        return standardDataImporter.compare("currency", CurrencyCreateParam.class, currencyService.listForImport(lock),
                Currency::getCurrencyCode, Currency::getCurrencyId);
    }
}
