package com.joeableframework.ecwms.modules.basedata.facade.impl;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.ExpiryTypeEnum;
import com.joeableframework.ecwms.common.enums.PackLevelEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.convert.PackConvert;
import com.joeableframework.ecwms.modules.basedata.convert.SkuBarcodeConvert;
import com.joeableframework.ecwms.modules.basedata.convert.SkuPackConvert;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.PackConvertParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuBarcodeParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuBarcodeQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuPackParam;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuBarcode;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuPack;
import com.joeableframework.ecwms.modules.basedata.facade.support.PackUnitConversion;
import com.joeableframework.ecwms.modules.basedata.facade.support.SkuPackagingEditor;
import com.joeableframework.ecwms.modules.basedata.service.IPackService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuBarcodeService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuPackService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuService;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SkuPackagingEditorTest {

    private final IPackService packs = mock(IPackService.class);
    private final ISkuPackService links = mock(ISkuPackService.class);
    private final ISkuBarcodeService barcodes = mock(ISkuBarcodeService.class);
    private final SkuPackagingEditor packaging = new SkuPackagingEditor(packs, links, barcodes,
            Mappers.getMapper(PackConvert.class), Mappers.getMapper(SkuPackConvert.class),
            Mappers.getMapper(SkuBarcodeConvert.class));

    @Test
    void addsAllLevelsByTheirDirectRatioAndChecksRepeatedUnits() {
        Pack pack = pack();
        var param = new PackConvertParam();
        param.setMainQty(new BigDecimal("5"));
        param.setInnerQty(new BigDecimal("3"));
        param.setOuterQty(new BigDecimal("2"));
        param.setPalletQty(BigDecimal.ONE);
        assertThat(PackUnitConversion.convert(pack, param)).isEqualByComparingTo("551");
        pack.setInnerUnit("001");
        assertThatThrownBy(() -> PackUnitConversion.validate(pack)).hasMessageContaining("一致");
        pack.setInnerQty(new BigDecimal("1.000000"));
        assertThat(PackUnitConversion.validate(pack)).hasSize(3);
        pack.setInnerQty(null);
        assertThatThrownBy(() -> PackUnitConversion.validate(pack)).hasMessageContaining("成对");
        pack.setInnerUnit(null);
        assertThatThrownBy(() -> PackUnitConversion.convert(pack, param)).hasMessageContaining("换算关系");
    }

    @Test
    void defaultMustBeAnEnabledUniqueBindingAndBarcodeMustUseConfiguredLevel() {
        var sku = sku();
        var link = new SkuPackParam();
        link.setPackId("pack");
        link.setEnabled(true);
        var code = new SkuBarcodeParam();
        code.setBarcode("001");
        code.setPackLevel(PackLevelEnum.OUTER);
        code.setPackId("pack");
        code.setEnabled(true);
        var pack = pack();
        when(packs.listByIdsForUpdate(Set.of("pack"))).thenReturn(List.of(pack));
        packaging.validate(sku, List.of(link), List.of(code));
        assertThatThrownBy(() -> packaging.validate(sku, List.of(link, link), List.of())).hasMessageContaining("重复");
        assertThatThrownBy(() -> packaging.validate(sku, List.of(link), List.of(code, code))).hasMessageContaining("条码重复");
        pack.setOuterQty(null);
        assertThatThrownBy(() -> packaging.validate(sku, List.of(link), List.of(code))).hasMessageContaining("层级");
        link.setEnabled(false);
        assertThatThrownBy(() -> packaging.validate(sku, List.of(link), List.of())).hasMessageContaining("默认包装");
    }

    @Test
    void scannerChecksClientAndWarehouseThenReturnsTheMatchedPackLevel() {
        var client = mock(DataAccessScope.class);
        var skus = mock(ISkuService.class);
        var facade = new SkuFacade(skus, barcodes, packs, null, null, null, client, mock(), mock(), null, packaging);
        var query = new SkuBarcodeQuery();
        query.setEntrusterId("client");
        query.setWarehouseId("warehouse");
        query.setBarcode("001");
        var code = new SkuBarcode();
        code.setSkuId("sku");
        code.setSkuPackId("link");
        code.setBarcode("001");
        code.setPackLevel(PackLevelEnum.OUTER);
        var link = new SkuPack();
        link.setSkuId("sku");
        link.setPackId("pack");
        link.setEnabled(true);
        when(barcodes.getEnabledByBarcode("client", "001")).thenReturn(Optional.of(code));
        when(skus.getOptById("sku")).thenReturn(Optional.of(sku()));
        when(links.getOptById("link")).thenReturn(Optional.of(link));
        when(packs.getOptById("pack")).thenReturn(Optional.of(pack()));
        var result = facade.doGetByBarcode(query).getData();
        verify(client).requireService("warehouse", "client");
        assertThat(result.getQuantity()).isEqualByComparingTo("24");
        assertThat(result.getUnit()).isEqualTo("003");
        assertThat(result.getBarcode()).isEqualTo("001");
        link.setEnabled(false);
        assertThatThrownBy(() -> facade.doGetByBarcode(query)).isInstanceOf(BusinessException.class);
    }

    @Test
    void rejectsDetailIdsFromOtherProductsAndFailedChildWrites() {
        var link = new SkuPackParam();
        link.setPackId("pack");
        link.setSkuPackId("foreign");
        assertThatThrownBy(() -> packaging.save(sku(), List.of(link), List.of(), true))
                .hasMessageContaining("不属于");
        link.setSkuPackId(null);
        assertThatThrownBy(() -> packaging.save(sku(), List.of(link), List.of(), true))
                .hasMessageContaining("写入失败");
    }

    @Test
    void verifiesStockWeightAndShelfLifeAtBoundary() {
        var sku = sku();
        sku.setMinStock(BigDecimal.ONE);
        sku.setMaxStock(BigDecimal.ZERO);
        assertThatThrownBy(() -> SkuFacade.checkQuantities(sku)).hasMessageContaining("库存");
        sku.setMaxStock(BigDecimal.ONE);
        sku.setConvertedGrossWeight(BigDecimal.ZERO);
        sku.setConvertedNetWeight(BigDecimal.ONE);
        assertThatThrownBy(() -> SkuFacade.checkQuantities(sku)).hasMessageContaining("毛重");
        sku.setConvertedGrossWeight(BigDecimal.ONE);
        assertThatThrownBy(() -> SkuFacade.checkQuantities(sku)).hasMessageContaining("单位");
        sku.setWeightUnit("011");
        sku.setExpiryType(ExpiryTypeEnum.RECEIPT);
        assertThatThrownBy(() -> SkuFacade.checkQuantities(sku)).hasMessageContaining("效期");
        sku.setExpiryDays(100);
        sku.setExpiryWarningDays(101);
        assertThatThrownBy(() -> SkuFacade.checkQuantities(sku)).hasMessageContaining("效期");
        sku.setExpiryWarningDays(100);
        SkuFacade.checkQuantities(sku);
    }

    private Sku sku() {
        var sku = new Sku();
        sku.setSkuId("sku");
        sku.setEntrusterId("client");
        sku.setPackId("pack");
        sku.setQtyUnit("001");
        sku.setEnabled(true);
        return sku;
    }

    private Pack pack() {
        var pack = new Pack();
        pack.setPackId("pack");
        pack.setMainUnit("001");
        pack.setInnerUnit("002");
        pack.setInnerQty(new BigDecimal("6"));
        pack.setOuterUnit("003");
        pack.setOuterQty(new BigDecimal("24"));
        pack.setPalletUnit("004");
        pack.setPalletQty(new BigDecimal("480"));
        pack.setEnabled(true);
        return pack;
    }
}
