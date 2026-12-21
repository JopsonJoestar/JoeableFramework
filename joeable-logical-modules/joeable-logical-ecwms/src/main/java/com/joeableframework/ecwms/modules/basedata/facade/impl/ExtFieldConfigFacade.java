package com.joeableframework.ecwms.modules.basedata.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.ExtScopeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.convert.ExtFieldConfigConvert;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldConfigUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.ExtFieldConfigRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.ExtFieldConfig;
import com.joeableframework.ecwms.modules.basedata.extfield.ExtFieldRules;
import com.joeableframework.ecwms.modules.basedata.facade.IExtFieldConfigFacade;
import com.joeableframework.ecwms.modules.basedata.facade.support.BaseDataUniqueKey;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IExtFieldConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExtFieldConfigFacade implements IExtFieldConfigFacade {

    private final IExtFieldConfigService extFieldConfigService;
    private final ICustomerService customerService;
    private final ExtFieldConfigConvert extFieldConfigConvert;
    private final ExtFieldRules extFieldRules;
    private final DataAccessScope dataAccessScope;
    private final AuditNameResolver auditNameResolver;

    @Override
    public R<PageResult<ExtFieldConfigRow>> doPageGrid(ExtFieldConfigPageQuery query) {
        var page = extFieldConfigService.listPage(query);
        var rows = page.getItems().stream().map(this::toRow).toList();
        if (!rows.isEmpty()) {
            var names = customerService.listIdentitiesByIds(rows.stream().map(ExtFieldConfigRow::getEntrusterId).distinct().toList())
                    .stream().collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
            rows.forEach(row -> row.setEntrusterName(names.get(row.getEntrusterId())));
            auditNameResolver.fillAudit(rows);
        }
        return R.ok(new PageResult<>(rows, page.getTotal()));
    }

    @Override
    public R<ExtFieldConfigRow> doGetById(String extFieldConfigId) {
        var row = toRow(requireConfig(extFieldConfigId, null));
        auditNameResolver.fillAudit(List.of(row));
        return R.ok(row);
    }

    @Override
    @Transactional
    public R<String> doCreate(ExtFieldConfigCreateParam param) {
        var customer = customerService.getByIdForUpdate(param.getEntrusterId())
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE));
        dataAccessScope.requireEntruster(customer);
        ExtFieldConfig config = extFieldConfigConvert.toEntity(param);
        extFieldRules.checkDefinition(config, param.getOptions());
        return BaseDataUniqueKey.unique(config, extFieldConfigService::save) ? R.ok(config.getExtFieldConfigId()) : R.fail(ResultCode.DATA_WRITE_FAILED);
    }

    @Override
    @Transactional
    public R<String> doUpdateById(ExtFieldConfigUpdateParam param) {
        ExtFieldConfig config = requireConfig(param.getExtFieldConfigId(), param.getVersion());
        if (!config.getEntrusterId().equals(param.getEntrusterId())) {
            return R.fail(ResultCode.IMMUTABLE_FIELD, "字段创建后不能变更委托人");
        }
        if (Boolean.TRUE.equals(config.getLocked()) && (!config.getFieldName().equals(param.getFieldName())
                || config.getExtScope() != param.getExtScope() || config.getDataType() != param.getDataType())) {
            return R.fail(ResultCode.RESOURCE_LOCKED, "已使用字段的属性键、作用域和数据类型不可修改");
        }
        extFieldConfigConvert.toEntity(param, config);
        extFieldRules.checkDefinition(config, param.getOptions());
        return BaseDataUniqueKey.unique(config, extFieldConfigService::updateById) ? R.ok(config.getExtFieldConfigId())
                : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional
    public R<Boolean> doEnabledById(ExtFieldConfigEnabledParam param) {
        ExtFieldConfig config = requireConfig(param.getExtFieldConfigId(), param.getVersion());
        return extFieldConfigService.updateEnabledById(config, param.getEnabled())
                ? R.ok(param.getEnabled()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional
    public R<Void> doDeleteById(ExtFieldConfigDeleteParam param) {
        ExtFieldConfig config = requireConfig(param.getExtFieldConfigId(), param.getVersion());
        if (Boolean.TRUE.equals(config.getLocked())) {
            return R.fail(ResultCode.RESOURCE_LOCKED, "已使用字段请停用，不能删除");
        }
        return extFieldConfigService.deleteByIdAndVersion(config) ? R.ok() : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    public R<List<ExtFieldConfigRow>> doList(String entrusterId, ExtScopeEnum extScope) {
        dataAccessScope.requireEntruster(entrusterId);
        if (extScope != ExtScopeEnum.PRODUCT && !dataAccessScope.hasPermission("Ecwms:BaseData:ExtFieldConfig:List")) {
            return R.fail(ResultCode.FORBIDDEN);
        }
        return R.ok(extFieldConfigService.listEnabled(entrusterId, extScope).stream().map(this::toRow).toList());
    }

    private ExtFieldConfigRow toRow(ExtFieldConfig config) {
        var row = extFieldConfigConvert.toRow(config);
        row.setOptions(extFieldRules.options(config));
        return row;
    }

    private ExtFieldConfig requireConfig(String id, Long version) {
        var config = extFieldConfigService.getOptById(id)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        var customer = customerService.getOptById(config.getEntrusterId())
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE));
        dataAccessScope.requireVisible(customer.getSysOrgCode(), customer.getCreateId());
        if (version != null && !version.equals(config.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return config;
    }
}
