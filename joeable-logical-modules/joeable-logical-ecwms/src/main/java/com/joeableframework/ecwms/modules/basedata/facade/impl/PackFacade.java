package com.joeableframework.ecwms.modules.basedata.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.catalog.StandardDataValidator;
import com.joeableframework.ecwms.modules.basedata.convert.PackConvert;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackConvertParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.PackRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;
import com.joeableframework.ecwms.modules.basedata.facade.IPackFacade;
import com.joeableframework.ecwms.modules.basedata.facade.support.BaseDataUniqueKey;
import com.joeableframework.ecwms.modules.basedata.facade.support.PackUnitConversion;
import com.joeableframework.ecwms.modules.basedata.service.IPackService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuPackService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PackFacade implements IPackFacade {

    private final IPackService packService;
    private final ISkuService skuService;
    private final ISkuPackService skuPackService;
    private final PackConvert packConvert;
    private final StandardDataValidator standardDataValidator;
    private final AuditNameResolver auditNameResolver;

    @Override
    public R<PageResult<PackRow>> doPageGrid(PackPageQuery query) {
        var page = packService.listPage(query);
        var rows = page.getItems().stream().map(packConvert::toRow).toList();
        auditNameResolver.fillAudit(rows);
        return R.ok(new PageResult<>(rows, page.getTotal()));
    }

    @Override
    public R<PackRow> doGetById(String packId) {
        var row = packService.getOptById(packId).map(packConvert::toRow)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        auditNameResolver.fillAudit(List.of(row));
        return R.ok(row);
    }

    @Override
    @Transactional
    public R<String> doCreate(PackCreateParam param) {
        Pack pack = packConvert.toEntity(param);
        PackUnitConversion.validate(pack).forEach(code -> standardDataValidator.requireUnit(code, null));
        return BaseDataUniqueKey.unique(pack, packService::save) ? R.ok(pack.getPackId()) : R.fail(ResultCode.DATA_WRITE_FAILED);
    }

    @Override
    @Transactional
    public R<String> doUpdateById(PackUpdateParam param) {
        Pack pack = requireCurrent(param.getPackId(), param.getVersion());
        if (referenced(pack) && (!pack.getMainUnit().equals(param.getMainUnit())
                || pack.getInnerUnit() != null && !pack.getInnerUnit().equals(param.getInnerUnit())
                || pack.getOuterUnit() != null && !pack.getOuterUnit().equals(param.getOuterUnit())
                || pack.getPalletUnit() != null && !pack.getPalletUnit().equals(param.getPalletUnit()))) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "包装已关联商品，不能替换或移除已有层级的单位");
        }
        packConvert.toEntity(param, pack);
        PackUnitConversion.validate(pack).forEach(code -> standardDataValidator.requireUnit(code, null));
        return BaseDataUniqueKey.unique(pack, packService::updateById) ? R.ok(pack.getPackId()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional
    public R<Boolean> doEnabledById(PackEnabledParam param) {
        Pack pack = requireCurrent(param.getPackId(), param.getVersion());
        if (!param.getEnabled() && skuService.existsByPackId(pack.getPackId())) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "请先更换商品的默认包装");
        }
        if (param.getEnabled()) {
            PackUnitConversion.validate(pack).forEach(code -> standardDataValidator.requireUnit(code, null));
        }
        return packService.updateEnabledById(pack, param.getEnabled())
                ? R.ok(param.getEnabled()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional
    public R<Void> doDeleteById(PackDeleteParam param) {
        Pack pack = requireCurrent(param.getPackId(), param.getVersion());
        if (referenced(pack)) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "包装已关联商品，不能删除");
        }
        return packService.deleteByIdAndVersion(pack) ? R.ok() : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    public R<BigDecimal> doConvert(PackConvertParam param) {
        Pack pack = packService.getOptById(param.getPackId()).filter(Pack::getEnabled)
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE, "请使用已启用的包装"));
        return R.ok(PackUnitConversion.convert(pack, param));
    }

    private Pack requireCurrent(String packId, Long version) {
        var packs = packService.listByIdsForUpdate(List.of(packId));
        if (packs.isEmpty()) {
            throw new BusinessException(ResultCode.RESOURCE_NOT_FOUND);
        }
        Pack pack = packs.getFirst();
        if (!version.equals(pack.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return pack;
    }

    private boolean referenced(Pack pack) {
        return skuService.existsByPackId(pack.getPackId()) || skuPackService.existsByPackId(pack.getPackId())
                || packService.existsLocinOrStockReference(pack.getPackId());
    }

    @Override
    public R<PageResult<BaseOption>> doOptions(BaseOptionQuery query) {
        return R.ok(packService.listOptions(query));
    }
}
