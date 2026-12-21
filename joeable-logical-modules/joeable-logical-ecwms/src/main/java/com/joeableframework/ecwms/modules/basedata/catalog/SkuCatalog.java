package com.joeableframework.ecwms.modules.basedata.catalog;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.convert.SkuCatalogConvert;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuCatalogQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuCatalogDetail;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuPackSnapshot;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuPack;
import com.joeableframework.ecwms.modules.basedata.service.IPackService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuBarcodeService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuPackService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuService;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
public class SkuCatalog {

    private final DataAccessScope access;
    private final StandardDataValidator standardData;
    private final PartnerCatalog partnerCatalog;
    private final ISkuService skuService;
    private final ISkuBarcodeService skuBarcodeService;
    private final ISkuPackService skuPackService;
    private final IPackService packService;
    private final SkuCatalogConvert skuCatalogConvert;
    private final JsonMapper json;

    private Sku product(String entrusterId, String skuId) {
        return skuService.getOptById(skuId)
                .filter(s -> entrusterId.equals(s.getEntrusterId()) && Boolean.TRUE.equals(s.getEnabled()))
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "商品不属于该委托人或已停用"));
    }

    public SkuCatalogDetail product(SkuCatalogQuery query) {
        access.requireService(query.getWarehouseId(), query.getEntrusterId());
        var sku = product(query.getEntrusterId(), query.getSkuId());
        var data = skuCatalogConvert.toProduct(sku);
        var ids = skuPackService.list(Wrappers.<SkuPack>lambdaQuery()
                        .eq(SkuPack::getSkuId, query.getSkuId()).eq(SkuPack::getEnabled, true))
                .stream().map(SkuPack::getPackId).toList();
        if (ids.isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "商品尚未维护有效包装");
        }
        data.setPacks(packService.listByIds(ids).stream().filter(p -> Boolean.TRUE.equals(p.getEnabled()))
                .map(skuCatalogConvert::toPack).toList());
        return data;
    }

    /** 单据及任务保存、审核共用同一校验，计量单位和包装比例一律取自已维护资料。 */
    public Snapshot snapshot(String entruster, String shipper, String supplier, String skuId, String packId,
                      String pieceUnit, BigDecimal piece, BigDecimal qty, String barcode) {
        partnerCatalog.requirePartner(entruster, shipper, CustomerTypeEnum.SHIPPER);
        partnerCatalog.requirePartner(entruster, supplier, CustomerTypeEnum.SUPPLIER);
        var sku = product(entruster, skuId);
        var binding = skuPackService.getOneOpt(Wrappers.<SkuPack>lambdaQuery().eq(SkuPack::getSkuId, skuId)
                        .eq(SkuPack::getPackId, packId).eq(SkuPack::getEnabled, true))
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择商品的有效包装"));
        var pack = packService.getOptById(packId).filter(p -> Boolean.TRUE.equals(p.getEnabled())
                        && p.getMainUnit().equals(sku.getQtyUnit()))
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "商品包装已失效"));
        if (qty.stripTrailingZeros().scale() > standardData.unit(sku.getQtyUnit()).getDecimalPlaces()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "数量超出商品主单位允许的精度");
        }
        if (pieceUnit != null && Stream.of(pack.getMainUnit(), pack.getInnerUnit(), pack.getOuterUnit(),
                pack.getPalletUnit()).noneMatch(pieceUnit::equals) || piece != null && pieceUnit == null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择有效的件数单位");
        }
        if (barcode != null && skuBarcodeService.getEnabledByBarcode(entruster, barcode)
                .filter(b -> skuId.equals(b.getSkuId()) && binding.getSkuPackId().equals(b.getSkuPackId())).isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "条码与商品包装不一致");
        }
        standardData.requireUnit(pieceUnit, null);
        return new Snapshot(sku, json.writeValueAsString(skuCatalogConvert.toPack(pack)));
    }

    public BigDecimal validateMeasures(Sku sku, String country, LocalDate production, LocalDate expiry,
                                BigDecimal net, BigDecimal gross, BigDecimal volume,
                                BigDecimal qty, BigDecimal price, String currency) {
        if (production != null && expiry != null && production.isAfter(expiry)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "到期日期不能早于生产日期");
        }
        if (gross != null && net != null && gross.compareTo(net) < 0) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "毛重不能小于净重");
        }
        if ((gross != null || net != null) && sku.getWeightUnit() == null
                || volume != null && sku.getVolumeUnit() == null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请先维护商品的重量或体积单位");
        }
        standardData.requireCountry(country);
        standardData.requireCurrency(currency);
        standardData.requireUnit(sku.getWeightUnit(), UnitTypeEnum.W);
        standardData.requireUnit(sku.getVolumeUnit(), UnitTypeEnum.V);
        if (price != null && currency == null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "填写价格时需要提供币别");
        }
        if (price == null) {
            return null;
        }
        var amount = price.multiply(qty).setScale(6, RoundingMode.HALF_UP);
        if (amount.precision() > 20) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "总金额超出允许范围");
        }
        return amount;
    }

    public SkuPackSnapshot readPack(String value) {
        return json.readValue(value, SkuPackSnapshot.class);
    }

    @Value
    public static class Snapshot {
        Sku sku;
        String pack;
    }
}
