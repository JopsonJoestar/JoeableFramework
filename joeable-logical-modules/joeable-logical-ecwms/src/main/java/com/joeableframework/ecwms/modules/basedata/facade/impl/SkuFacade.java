package com.joeableframework.ecwms.modules.basedata.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.ExtScopeEnum;
import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.catalog.StandardDataValidator;
import com.joeableframework.ecwms.modules.basedata.convert.SkuConvert;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuBarcodeParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuBarcodeQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuPackParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuDetail;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuRow;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuScanResult;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.ExtFieldConfig;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.basedata.extfield.ExtFieldRules;
import com.joeableframework.ecwms.modules.basedata.facade.ISkuFacade;
import com.joeableframework.ecwms.modules.basedata.facade.support.BaseDataUniqueKey;
import com.joeableframework.ecwms.modules.basedata.facade.support.SkuPackagingEditor;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IExtFieldConfigService;
import com.joeableframework.ecwms.modules.basedata.service.IPackService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuBarcodeService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SkuFacade implements ISkuFacade {

    private final ISkuService skuService;
    private final ISkuBarcodeService skuBarcodeService;
    private final IPackService packService;
    private final ICustomerService customerService;
    private final IExtFieldConfigService extFieldConfigService;
    private final SkuConvert skuConvert;
    private final DataAccessScope dataAccessScope;
    private final StandardDataValidator standardDataValidator;
    private final AuditNameResolver auditNameResolver;
    private final ExtFieldRules extFieldRules;
    private final SkuPackagingEditor skuPackagingEditor;

    @Override
    @Transactional(readOnly = true)
    public R<PageResult<SkuRow>> doPageGrid(SkuPageQuery query) {
        List<ExtFieldConfig> configs = List.of();
        if (StringUtils.hasText(query.getEntrusterId())) {
            dataAccessScope.requireEntruster(query.getEntrusterId());
            configs = extFieldConfigService.listEnabled(query.getEntrusterId(), ExtScopeEnum.PRODUCT);
        }
        var attributes = extFieldRules.filters(query.getSkuExtJson(), configs);
        List<String> skuIds = List.of();
        if (StringUtils.hasText(query.getBarcode())) {
            skuIds = skuBarcodeService.listSkuIdsByBarcode(query.getEntrusterId(), query.getBarcode());
            if (skuIds.isEmpty()) {
                return R.ok(new PageResult<>(List.of(), 0L));
            }
        }
        var page = skuService.listPage(query, skuIds, attributes);
        List<SkuRow> rows = new ArrayList<>();
        for (var sku : page.getItems()) {
            SkuRow row = skuConvert.toRow(sku);
            if (!configs.isEmpty()) {
                row.setSkuExtJson(extFieldRules.visible(sku.getSkuExtJson(), configs, ExtFieldConfig::getListVisible));
            }
            rows.add(row);
        }
        if (!rows.isEmpty()) {
            var clients = customerService.listIdentitiesByIds(rows.stream().map(SkuRow::getEntrusterId).distinct().toList())
                    .stream().collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
            var packs = packService.listByIds(rows.stream().map(SkuRow::getPackId).distinct().toList())
                    .stream().collect(Collectors.toMap(Pack::getPackId, Pack::getPackName));
            rows.forEach(row -> {
                row.setEntrusterName(clients.get(row.getEntrusterId()));
                row.setPackName(packs.get(row.getPackId()));
            });
            auditNameResolver.fillAudit(rows);
        }
        return R.ok(new PageResult<>(rows, page.getTotal()));
    }

    @Override
    @Transactional(readOnly = true)
    public R<SkuDetail> doGetById(String skuId) {
        Sku sku = requireCurrent(skuId, null);
        var detail = skuConvert.toDetail(sku);
        var configs = extFieldConfigService.listEnabled(sku.getEntrusterId(), ExtScopeEnum.PRODUCT);
        boolean canEdit = dataAccessScope.hasPermission("Ecwms:BaseData:Sku:UpdateById");
        detail.setSkuExtJson(extFieldRules.visible(sku.getSkuExtJson(), configs,
                field -> field.getDetailVisible() || canEdit && field.getFormVisible()));
        customerService.getOptById(sku.getEntrusterId()).ifPresent(c -> detail.setEntrusterName(c.getCustomerName()));
        skuPackagingEditor.fillDetail(detail);
        auditNameResolver.fillAudit(List.of(detail));
        return R.ok(detail);
    }

    @Override
    @Transactional
    public R<String> doCreate(SkuCreateParam param) {
        var client = customerService.getByIdForUpdate(param.getEntrusterId())
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE));
        dataAccessScope.requireEntruster(client);
        Sku sku = skuConvert.toEntity(param);
        sku.setSysOrgCode(client.getSysOrgCode());
        return save(sku, param.getPacks(), param.getBarcodes(), param.getSkuExtJson(), true);
    }

    @Override
    @Transactional
    public R<String> doUpdateById(SkuUpdateParam param) {
        Sku sku = requireCurrent(param.getSkuId(), param.getVersion());
        if (!sku.getEntrusterId().equals(param.getEntrusterId()) || !sku.getSkuCode().equals(param.getSkuCode())) {
            return R.fail(ResultCode.IMMUTABLE_FIELD, "商品建档后不可变更委托人和商品编码");
        }
        dataAccessScope.requireEntruster(sku.getEntrusterId());
        if (!sku.getQtyUnit().equals(param.getQtyUnit()) && skuService.existsLocinOrStockReference(sku.getSkuId())) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "已有入库或库存记录，不能更换商品主单位");
        }
        skuConvert.toEntity(param, sku);
        return save(sku, param.getPacks(), param.getBarcodes(), param.getSkuExtJson(), false);
    }

    private R<String> save(Sku sku, List<SkuPackParam> packs, List<SkuBarcodeParam> barcodes,
                           Map<String, Object> attributes, boolean creating) {
        checkQuantities(sku);
        standardDataValidator.requireCountry(sku.getCountryCode());
        standardDataValidator.requireUnit(sku.getQtyUnit(), null);
        standardDataValidator.requireUnit(sku.getSizeUnit(), UnitTypeEnum.L);
        standardDataValidator.requireUnit(sku.getAreaUnit(), UnitTypeEnum.A);
        standardDataValidator.requireUnit(sku.getVolumeUnit(), UnitTypeEnum.V);
        standardDataValidator.requireUnit(sku.getWeightUnit(), UnitTypeEnum.W);
        skuPackagingEditor.validate(sku, packs, barcodes);
        var configs = extFieldConfigService.listEnabled(sku.getEntrusterId(), ExtScopeEnum.PRODUCT);
        var firstUses = extFieldRules.merge(sku, attributes, configs);
        if (creating ? !BaseDataUniqueKey.unique(sku, skuService::save) : !skuService.updateById(sku)) {
            return R.fail(creating ? ResultCode.DATA_WRITE_FAILED : ResultCode.VERSION_CONFLICT);
        }
        for (var config : firstUses) {
            if (!extFieldConfigService.updateLockedById(config)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT, "扩展字段配置已变化，请刷新后重试");
            }
        }
        skuPackagingEditor.save(sku, packs, barcodes, creating);
        return R.ok(sku.getSkuId());
    }

    static void checkQuantities(Sku sku) {
        if (sku.getMinStock() != null && sku.getMaxStock() != null && sku.getMinStock().compareTo(sku.getMaxStock()) > 0) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "最小库存不能大于最大库存");
        }
        if (sku.getConvertedNetWeight() != null && sku.getConvertedGrossWeight() != null
                && sku.getConvertedNetWeight().compareTo(sku.getConvertedGrossWeight()) > 0) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "毛重不能小于净重");
        }
        if ((sku.getExpiryType() == null) != (sku.getExpiryDays() == null)
                || sku.getExpiryWarningDays() != null && (sku.getExpiryDays() == null
                || sku.getExpiryWarningDays() > sku.getExpiryDays())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请同时填写效期类型和天数，预警天数不得大于效期天数");
        }
        if ((sku.getSkuLength() != null || sku.getSkuWidth() != null || sku.getSkuHeight() != null) && sku.getSizeUnit() == null
                || sku.getConvertedArea() != null && sku.getAreaUnit() == null
                || sku.getConvertedVolume() != null && sku.getVolumeUnit() == null
                || (sku.getConvertedGrossWeight() != null || sku.getConvertedNetWeight() != null) && sku.getWeightUnit() == null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请为已填写的物理属性指定对应单位");
        }
    }

    @Override
    @Transactional
    public R<Boolean> doEnabledById(SkuEnabledParam param) {
        Sku sku = requireCurrent(param.getSkuId(), param.getVersion());
        if (param.getEnabled()) {
            dataAccessScope.requireEntruster(sku.getEntrusterId());
        }
        return skuService.updateEnabledById(sku, param.getEnabled())
                ? R.ok(param.getEnabled()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional
    public R<Void> doDeleteById(SkuDeleteParam param) {
        Sku sku = requireCurrent(param.getSkuId(), param.getVersion());
        if (skuService.existsLocinOrStockReference(sku.getSkuId())) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "商品已被入库或库存引用");
        }
        if (!skuService.deleteByIdAndVersion(sku)) {
            return R.fail(ResultCode.VERSION_CONFLICT);
        }
        skuPackagingEditor.delete(sku.getSkuId());
        return R.ok();
    }

    @Override
    @Transactional(readOnly = true)
    public R<SkuScanResult> doGetByBarcode(SkuBarcodeQuery query) {
        if (query.getWarehouseId() == null) {
            dataAccessScope.requireEntruster(query.getEntrusterId());
        } else {
            dataAccessScope.requireService(query.getWarehouseId(), query.getEntrusterId());
        }
        var barcode = skuBarcodeService.getEnabledByBarcode(query.getEntrusterId(), query.getBarcode())
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "未找到有效商品条码"));
        Sku sku = skuService.getOptById(barcode.getSkuId())
                .filter(s -> query.getEntrusterId().equals(s.getEntrusterId()) && Boolean.TRUE.equals(s.getEnabled()))
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE, "条码对应商品不可用"));
        if (query.getWarehouseId() == null) {
            dataAccessScope.requireVisible(sku.getSysOrgCode(), sku.getCreateId());
        }
        return R.ok(skuPackagingEditor.scan(sku, barcode));
    }

    private Sku requireCurrent(String skuId, Long version) {
        Sku sku = skuService.getOptById(skuId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        dataAccessScope.requireVisible(sku.getSysOrgCode(), sku.getCreateId());
        if (version != null && !version.equals(sku.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return sku;
    }

    @Override
    public R<PageResult<BaseOption>> doOptions(BaseOptionQuery query) {
        if (query.getWarehouseId() != null) {
            if (query.getEntrusterId() == null) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请先选择服务委托人");
            }
            dataAccessScope.requireService(query.getWarehouseId(), query.getEntrusterId());
            return R.ok(skuService.listServedOptions(query));
        }
        return R.ok(skuService.listOptions(query));
    }
}
