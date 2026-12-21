package com.joeableframework.ecwms.modules.basedata.facade.support;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.convert.PackConvert;
import com.joeableframework.ecwms.modules.basedata.convert.SkuBarcodeConvert;
import com.joeableframework.ecwms.modules.basedata.convert.SkuPackConvert;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuBarcodeParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuPackParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuDetail;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuScanResult;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuBarcode;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuPack;
import com.joeableframework.ecwms.modules.basedata.service.IPackService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuBarcodeService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuPackService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 商品编辑以主档版本保护全量包装和条码。明细仅在主档事务中写入。 */
@Component
@RequiredArgsConstructor
public class SkuPackagingEditor {

    private final IPackService packService;
    private final ISkuPackService skuPackService;
    private final ISkuBarcodeService skuBarcodeService;
    private final PackConvert packConvert;
    private final SkuPackConvert skuPackConvert;
    private final SkuBarcodeConvert skuBarcodeConvert;

    public void fillDetail(SkuDetail detail) {
        var relations = skuPackService.listBySkuId(detail.getSkuId());
        var packs = packService.listByIds(relations.stream().map(SkuPack::getPackId).toList()).stream()
                .collect(Collectors.toMap(Pack::getPackId, packConvert::toRow));
        var byRelationId = relations.stream().collect(Collectors.toMap(SkuPack::getSkuPackId, SkuPack::getPackId));
        if (packs.containsKey(detail.getPackId())) {
            detail.setPackName(packs.get(detail.getPackId()).getPackName());
        }
        detail.setPacks(relations.stream().map(relation -> {
            var row = skuPackConvert.toRow(relation);
            row.setPack(packs.get(relation.getPackId()));
            return row;
        }).toList());
        detail.setBarcodes(skuBarcodeService.listBySkuId(detail.getSkuId()).stream().map(barcode -> {
            var row = skuBarcodeConvert.toRow(barcode);
            row.setPackId(byRelationId.get(barcode.getSkuPackId()));
            return row;
        }).toList());
    }

    public void validate(Sku sku, List<SkuPackParam> packs, List<SkuBarcodeParam> barcodes) {
        Set<String> ids = new LinkedHashSet<>();
        Set<String> active = new HashSet<>();
        for (var item : packs) {
            if (!ids.add(item.getPackId())) {
                throw new BusinessException(ResultCode.DUPLICATE_ITEM, "商品不能重复关联同一包装");
            }
            if (item.getEnabled()) {
                active.add(item.getPackId());
            }
        }
        if (!active.contains(sku.getPackId())) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "请选择一个有效的默认包装");
        }
        var definitions = packService.listByIdsForUpdate(ids).stream()
                .collect(Collectors.toMap(Pack::getPackId, Function.identity()));
        for (String id : ids) {
            Pack pack = definitions.get(id);
            if (pack == null || !sku.getQtyUnit().equals(pack.getMainUnit())
                    || active.contains(id) && !Boolean.TRUE.equals(pack.getEnabled())) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "包装不可用或主单位与商品不一致");
            }
        }
        Set<String> codes = new HashSet<>();
        for (var barcode : barcodes) {
            if (!codes.add(barcode.getBarcode())) {
                throw new BusinessException(ResultCode.DUPLICATE_ITEM, "商品条码重复");
            }
            Pack pack = definitions.get(barcode.getPackId());
            if (pack == null || PackUnitConversion.ratio(pack, barcode.getPackLevel()) == null
                    || barcode.getEnabled() && !active.contains(barcode.getPackId())) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "请为条码选择有效的商品包装和层级");
            }
        }
    }

    public void save(Sku sku, List<SkuPackParam> packs, List<SkuBarcodeParam> barcodes, boolean creating) {
        var skuId = sku.getSkuId();
        Map<String, SkuPack> byPackId = new HashMap<>();
        Map<String, SkuBarcode> byBarcode = new HashMap<>();
        if (!creating) {
            skuPackService.listBySkuId(skuId).forEach(row -> byPackId.put(row.getPackId(), row));
            skuBarcodeService.listBySkuId(skuId).forEach(row -> byBarcode.put(row.getBarcode(), row));
        }
        Map<String, String> relationIds = new HashMap<>();
        for (var item : packs) {
            SkuPack relation = byPackId.remove(item.getPackId());
            if (item.getSkuPackId() != null && (relation == null || !item.getSkuPackId().equals(relation.getSkuPackId()))) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "商品包装不属于当前商品");
            }
            if (relation == null) {
                relation = skuPackConvert.toEntity(item);
                relation.setSkuId(skuId);
                checkWrite(BaseDataUniqueKey.unique(relation, skuPackService::save));
            } else {
                skuPackConvert.toEntity(item, relation);
                checkWrite(skuPackService.updateById(relation));
            }
            relationIds.put(item.getPackId(), relation.getSkuPackId());
        }
        // 条码按其业务键匹配，可同时调整多行的包装层级；不接受其他商品或重复的明细主键。
        Set<String> barcodeIds = byBarcode.values().stream().map(SkuBarcode::getSkuBarcodeId).collect(Collectors.toSet());
        for (var item : barcodes) {
            if (item.getSkuBarcodeId() != null && !barcodeIds.remove(item.getSkuBarcodeId())) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "商品条码主键重复或不属于当前商品");
            }
            SkuBarcode barcode = byBarcode.remove(item.getBarcode());
            if (barcode == null) {
                barcode = skuBarcodeConvert.toEntity(item);
                barcode.setEntrusterId(sku.getEntrusterId());
                barcode.setSkuId(skuId);
                barcode.setSkuPackId(relationIds.get(item.getPackId()));
                checkWrite(BaseDataUniqueKey.unique(barcode, skuBarcodeService::save));
            } else {
                skuBarcodeConvert.toEntity(item, barcode);
                barcode.setSkuPackId(relationIds.get(item.getPackId()));
                checkWrite(skuBarcodeService.updateById(barcode));
            }
        }
        byBarcode.values().forEach(row -> checkWrite(skuBarcodeService.deleteById(row.getSkuBarcodeId())));
        byPackId.values().forEach(row -> checkWrite(skuPackService.deleteById(row.getSkuPackId())));
    }

    public void delete(String skuId) {
        skuBarcodeService.listBySkuId(skuId).forEach(row -> checkWrite(skuBarcodeService.deleteById(row.getSkuBarcodeId())));
        skuPackService.listBySkuId(skuId).forEach(row -> checkWrite(skuPackService.deleteById(row.getSkuPackId())));
    }

    private void checkWrite(boolean success) {
        if (!success) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "商品包装或条码写入失败，请刷新后重试");
        }
    }

    public SkuScanResult scan(Sku sku, SkuBarcode barcode) {
        var relation = skuPackService.getOptById(barcode.getSkuPackId())
                .filter(r -> sku.getSkuId().equals(r.getSkuId()) && r.getEnabled())
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE, "条码对应商品包装不可用"));
        var pack = packService.getOptById(relation.getPackId()).filter(Pack::getEnabled)
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE, "包装不可用"));
        BigDecimal quantity = PackUnitConversion.ratio(pack, barcode.getPackLevel());
        if (quantity == null) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "条码对应包装层级不可用");
        }
        SkuScanResult result = new SkuScanResult();
        result.setSkuId(sku.getSkuId());
        result.setSkuCode(sku.getSkuCode());
        result.setSkuName(sku.getSkuName());
        result.setEntrusterId(sku.getEntrusterId());
        result.setQtyUnit(sku.getQtyUnit());
        result.setBarcode(barcode.getBarcode());
        result.setSkuPackId(relation.getSkuPackId());
        result.setPackId(pack.getPackId());
        result.setPackName(pack.getPackName());
        result.setPackLevel(barcode.getPackLevel());
        result.setQuantity(quantity);
        result.setUnit(PackUnitConversion.unit(pack, barcode.getPackLevel()));
        return result;
    }
}
