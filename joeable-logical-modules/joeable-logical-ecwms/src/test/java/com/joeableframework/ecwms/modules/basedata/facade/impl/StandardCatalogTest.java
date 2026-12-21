package com.joeableframework.ecwms.modules.basedata.facade.impl;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.convert.CountryConvert;
import com.joeableframework.ecwms.modules.basedata.convert.CurrencyConvert;
import com.joeableframework.ecwms.modules.basedata.convert.UnitConvert;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.StandardImportParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportPreview;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.StandardImportRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Country;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.basedata.service.ICountryService;
import com.joeableframework.ecwms.modules.basedata.service.ICurrencyService;
import com.joeableframework.ecwms.modules.basedata.service.IUnitService;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StandardCatalogTest {

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private final IUnitService units = mock(IUnitService.class);
    private final ICountryService countries = mock(ICountryService.class);
    private final ICurrencyService currencies = mock(ICurrencyService.class);
    private final BaseAccess access = mock(BaseAccess.class);
    private final StandardCatalog catalog = new StandardCatalog(JsonMapper.builder().build(), FACTORY.getValidator(), access, units);
    private final UnitFacade unit = new UnitFacade(units, Mappers.getMapper(UnitConvert.class), access, catalog);
    private final CountryFacade country = new CountryFacade(countries, Mappers.getMapper(CountryConvert.class), access, catalog);
    private final CurrencyFacade currency = new CurrencyFacade(currencies, Mappers.getMapper(CurrencyConvert.class), access, catalog);

    @AfterAll
    static void closeValidator() {
        FACTORY.close();
    }

    @Test
    void validatesAllPublishedEntriesAndCommonDefaults() {
        var measures = unit.doImportPreview().getData();
        var regions = country.doImportPreview().getData();
        var money = currency.doImportPreview().getData();
        checkCatalog(measures, 127, 29);
        checkCatalog(regions, 274, 36);
        checkCatalog(money, 30, 16);
        assertThat(row(measures, "001").getStandard()).containsEntry("unitName", "台");
        assertThat(row(regions, "601").getStandard()).containsEntry("isoNumeric", "036");
        assertThat(row(regions, "150").getStandard()).containsEntry("isoAlpha3", "GEO");
        assertThat(row(regions, "337").getStandard()).containsEntry("isoAlpha3", "GEO");
        assertThat(row(regions, "702").getStandard()).doesNotContainKey("isoNumeric");
        assertThat(row(money, "300").getStandard()).containsEntry("isoNumeric", "978");
        assertThat(row(money, "116").getStandard()).containsEntry("decimalPlaces", "0");
    }

    @Test
    void insertsBaseFirstAndRecognizesTheSameConversionAtDatabaseScale() {
        List<Unit> saved = new ArrayList<>();
        when(units.save(any())).thenAnswer(call -> {
            Unit item = call.getArgument(0);
            item.setUnitId("id-" + item.getUnitCode());
            item.setVersion(0L);
            saved.add(item);
            return true;
        });
        var result = unit.doImport(submit(unit.doImportPreview().getData(), false, "036")).getData();
        assertThat(result.getCreated()).containsExactly("035", "036");
        assertThat(saved.getLast().getBaseUnitId()).isEqualTo("id-035");
        saved.getLast().setConversionRate(new BigDecimal("0.001000000000"));
        when(units.listForImport(false)).thenReturn(saved);
        when(units.listForImport(true)).thenReturn(saved);
        var again = unit.doImportPreview().getData();
        assertThat(row(again, "036").getChanges()).isEmpty();
        assertThat(unit.doImport(submit(again, false, "036")).getData().getSkipped()).containsExactly("036");
        // 即便都是重量类基准，同码的其他重量单位也不能用作千克。
        saved.getFirst().setUnitName("磅");
        assertThat(row(unit.doImportPreview().getData(), "036").getInvalidBase()).isTrue();
        saved.getFirst().setUnitName("千克");
        saved.getFirst().setEnabled(false);
        assertThat(row(unit.doImportPreview().getData(), "036").getInvalidBase()).isTrue();
    }

    @Test
    void overwritePreservesManualSymbolWhenCatalogDoesNotDefineOne() {
        var old = new Unit();
        old.setUnitCode("011");
        old.setUnitId("existing");
        old.setUnitName("旧名称");
        old.setUnitSymbol("pcs");
        old.setVersion(0L);
        when(units.listForImport(false)).thenReturn(List.of(old));
        when(units.listForImport(true)).thenReturn(List.of(old));
        when(access.hasPermission("Ecwms:BaseData:Unit:UpdateById")).thenReturn(true);
        when(units.updateById(old)).thenReturn(true);
        var preview = unit.doImportPreview().getData();
        assertThat(row(preview, "011").getChanges()).doesNotContain("unitSymbol");
        assertThat(unit.doImport(submit(preview, true, "011")).getData().getUpdated()).containsExactly("011");
        assertThat(old.getUnitName()).isEqualTo("件");
        assertThat(old.getUnitSymbol()).isEqualTo("pcs");
    }

    @Test
    void referencedCountUnitCannotBeRedefinedEvenWithWritePermission() {
        var old = new Unit();
        old.setUnitCode("001");
        old.setUnitId("existing");
        old.setUnitName("验收千克");
        old.setVersion(0L);
        when(units.existsUsageByUnitCode("001")).thenReturn(true);
        when(units.listForImport(false)).thenReturn(List.of(old));
        when(units.listForImport(true)).thenReturn(List.of(old));
        when(access.hasPermission("Ecwms:BaseData:Unit:UpdateById")).thenReturn(true);
        var preview = unit.doImportPreview().getData();
        assertThat(row(preview, "001").getReferenced()).isTrue();
        assertThat(unit.doImport(submit(preview, true, "001")).getData().getRestricted()).containsExactly("001");
        verify(units, never()).updateById(any());
    }

    @Test
    void overwriteNeedsEditPermissionKeepsManualFieldsAndDetectsStalePreview() {
        var old = new Country();
        old.setCountryId("id");
        old.setCountryCode("142");
        old.setCountryName("自定义");
        old.setEnabled(false);
        old.setVersion(0L);
        old.setRemark("保留");
        old.setSortNo(8);
        old.setHelpCode("Z");
        when(countries.listForImport(false)).thenReturn(List.of(old));
        when(countries.listForImport(true)).thenReturn(List.of(old));
        var preview = country.doImportPreview().getData();
        assertThat(country.doImport(submit(preview, false, "142")).getData().getSkipped()).containsExactly("142");
        var request = submit(preview, true, "142");
        assertThatThrownBy(() -> country.doImport(request)).isInstanceOfSatisfying(BusinessException.class,
                ex -> assertThat(ex.getCode()).isEqualTo(4003));
        when(access.hasPermission("Ecwms:BaseData:Country:UpdateById")).thenReturn(true);
        when(countries.updateById(old)).thenReturn(true);
        assertThat(country.doImport(request).getData().getUpdated()).containsExactly("142");
        assertThat(old.getCountryName()).isEqualTo("中国");
        assertThat(old.getCountryId()).isEqualTo("id");
        assertThat(old.getRemark()).isEqualTo("保留");
        assertThat(old.getHelpCode()).isEqualTo("Z");
        assertThat(old.getSortNo()).isEqualTo(8);
        assertThat(old.getEnabled()).isFalse();
        old.setVersion(1L);
        assertThatThrownBy(() -> country.doImport(request)).isInstanceOfSatisfying(BusinessException.class,
                ex -> assertThat(ex.getCode()).isEqualTo(4103));
    }

    @Test
    void unknownAndRepeatedCodesFailBeforeWriting() {
        var preview = currency.doImportPreview().getData();
        assertThatThrownBy(() -> currency.doImport(submit(preview, false, "142", "999"))).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> currency.doImport(submit(preview, false, "142", "142"))).isInstanceOf(BusinessException.class);
        verify(currencies, never()).save(any());
    }

    private static StandardImportParam submit(StandardImportPreview preview, boolean overwrite, String... codes) {
        var param = new StandardImportParam();
        param.setCodes(List.of(codes));
        param.setPreviewVersion(preview.getPreviewVersion());
        param.setOverwrite(overwrite);
        return param;
    }

    private static StandardImportRow row(StandardImportPreview preview, String code) {
        return preview.getItems().stream().filter(item -> code.equals(item.getCode())).findFirst().orElseThrow();
    }

    private static void checkCatalog(StandardImportPreview preview, int count, int common) {
        assertThat(preview.getItems()).hasSize(count).extracting(StandardImportRow::getCode).doesNotHaveDuplicates();
        assertThat(preview.getItems()).filteredOn(StandardImportRow::getCommon).hasSize(common);
        assertThat(preview.getPreviewVersion()).matches("[0-9a-f]{64}");
    }
}
