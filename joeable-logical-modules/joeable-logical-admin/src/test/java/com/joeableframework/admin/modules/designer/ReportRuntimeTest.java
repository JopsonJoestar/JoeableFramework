package com.joeableframework.admin.modules.designer;

import com.joeableframework.admin.modules.designer.application.*;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportCommands.Copy;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportFontInfo;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportRuntime;
import com.joeableframework.admin.modules.designer.domain.entity.SysReportDatasetParam;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.admin.modules.designer.dto.record.Snapshot;
import com.joeableframework.admin.modules.designer.engine.ReportEngine;
import com.joeableframework.admin.modules.designer.engine.ReportValues;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.*;
import java.util.HexFormat;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportRuntimeTest {
    ReportDefinition.Param param(String code, String type, Object value) {
        var param = new ReportDefinition.Param();
        param.setSysReportDatasetParamId(ReportEngineTest.id()); param.setParamCode(code); param.setParamName(code);
        param.setDataType(type); param.setDefaultValue(value); param.setControlType(type.endsWith("_ARRAY") ? "MultiSelect" : "Input");
        return param;
    }

    @Test void publicConditionsArePresenceAwareAndSharedAcrossDatasets() {
        var definition = ReportEngineTest.template();
        var first = ReportEngineTest.dataset(definition, "first", "value");
        var second = ReportEngineTest.dataset(definition, "second", "value");
        for (var ds : definition.getDatasets()) ds.setParams(new ArrayList<>(List.of(
                param("codes", "STRING_ARRAY", List.of("default")), param("enabled", "BOOLEAN", true),
                param("amount", "DECIMAL", "12.50"), param("note", "STRING", "default"))));
        var input = new LinkedHashMap<String, Object>();
        input.put("codes", List.of()); input.put("enabled", false); input.put("amount", "0"); input.put("note", null);
        var distributed = ReportRuntimeParameters.distribute(definition, input);
        assertThat(distributed.get(first.getSysReportDatasetId())).containsEntry("codes", List.of()).containsEntry("enabled", false)
                .containsEntry("amount", BigDecimal.ZERO).containsEntry("note", null).isEqualTo(distributed.get(second.getSysReportDatasetId()));
        second.getParams().get(0).setRequired(true);
        assertThatThrownBy(() -> ReportRuntimeParameters.distribute(definition, input)).hasMessageContaining("必填");
        assertThatThrownBy(() -> ReportRuntimeParameters.distribute(definition, Map.of("injected", 1))).hasMessageContaining("未声明");
        second.getParams().get(0).setDefaultValue(List.of("different"));
        assertThatThrownBy(() -> ReportRuntimeParameters.definitions(definition)).hasMessageContaining("冲突").hasMessageContaining("codes");
    }

    @Test void arraysRejectInvalidElementsAndKeepDecimalPrecision() throws Exception {
        String precise = "12345678901234567890.1234567890123456789";
        assertThat(ReportValues.stored(ReportValues.typed(List.of(precise, "0"), "DECIMAL_ARRAY"))).isEqualTo(List.of(precise, "0"));
        for (Object invalid : List.of("", List.of(1), List.of(""), List.of(Map.of()), List.of(List.of("a")), Collections.nCopies(1001, "a")))
            assertThatThrownBy(() -> ReportValues.typed(invalid, "STRING_ARRAY")).hasMessageContaining("校验失败");
        assertThatThrownBy(() -> ReportValues.typed(Arrays.asList("a", null), "STRING_ARRAY")).hasMessageContaining("校验失败");
        var serialized = ReportJson.createMapper().readTree(ReportJson.createMapper().writeValueAsString(param("numbers", "DECIMAL_ARRAY", List.of(new BigDecimal(precise)))));
        assertThat(serialized.get("defaultValue").get(0).isTextual()).isTrue();
        assertThat(serialized.get("defaultValue").get(0).asText()).isEqualTo(precise);
    }

    @Test void writesServedFontFixtureForRuntimeBrowserAndPdfComparison() throws Exception {
        var fonts = new ReportFonts("");
        var catalog = fonts.catalog().stream().filter(ReportFontInfo::available).toList();
        var directory = Path.of("target/designer-verification/runtime-fonts");
        Files.createDirectories(directory);
        for (var font : catalog) for (var face : font.faces()) {
            byte[] bytes = fonts.bytes(font.family(), face.weight() == 700, face.italic(), face.version());
            assertThat(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes))).isEqualTo(face.version());
            Files.write(directory.resolve(face.version() + ".font"), bytes);
        }
        Files.writeString(directory.resolve("catalog.json"), ReportJson.createMapper().writeValueAsString(catalog));
    }

    @Test void codeLookupRejectsMissingDuplicateDisabledAndReturnsFrozenResult() throws Exception {
        var fixture = new ReportPersistenceTest(); fixture.setup();
        var definition = ReportEngineTest.template(); fixture.stored(definition);
        assertThatThrownBy(() -> fixture.runtime.doRuntimeDefinition("missing")).hasMessageContaining("不存在");
        var entity = fixture.reportConvert.toEntity(definition);
        when(fixture.reports.getOptById(definition.getSysReportId())).thenReturn(java.util.Optional.of(entity));
        when(fixture.reports.findByCode("duplicate")).thenReturn(List.of(entity, entity));
        assertThatThrownBy(() -> fixture.runtime.doRuntimeDefinition("duplicate")).hasMessageContaining("重复");
        when(fixture.reports.findByCode(definition.getReportCode())).thenReturn(List.of(entity));
        assertThat(fixture.runtime.doRuntimeDefinition(definition.getReportCode()).reportName()).isEqualTo(definition.getReportName());
        verify(fixture.runner, never()).run(any(), anyMap());
        verify(fixture.runner, never()).runByCode(any(), anyMap());
        var report = new ReportEngine(fixture.expressions, fixture.validator)
                .expand(ReportEngineTest.id(), definition, Map.of(), Map.of());
        when(fixture.runner.runByCode(any(), anyMap())).thenReturn(report);
        when(fixture.runner.expiresIn(report.runId())).thenReturn(599L);
        assertThat(fixture.runtime.doRunByCode(new ReportRuntime.Run(definition.getReportCode(), Map.of())).expiresIn()).isEqualTo(599);
        when(fixture.runner.snapshot(report.runId())).thenReturn(new Snapshot(1, "user", "identity", "org", definition, report, Map.of()));
        entity.setReportName("后续更名");
        assertThat(fixture.runtime.doRunResult(report.runId()).definition().getReportName()).isEqualTo(definition.getReportName());
        entity.setDisabled(true);
        assertThatThrownBy(() -> fixture.runtime.doRuntimeDefinition(definition.getReportCode())).hasMessageContaining("停用");
        assertThatThrownBy(() -> fixture.runtime.doRunResult(report.runId())).hasMessageContaining("停用");
        when(fixture.reports.getOptById(definition.getSysReportId())).thenReturn(java.util.Optional.empty());
        assertThatThrownBy(() -> fixture.runtime.doRunResult(report.runId())).hasMessageContaining("不存在");
    }

    @Test void numericArrayDefaultsSaveAsStringsAndReloadAsDecimals() throws Exception {
        var fixture = new ReportPersistenceTest(); fixture.setup();
        var definition = ReportEngineTest.template(); definition.setSysReportId(null);
        var dataset = ReportEngineTest.dataset(definition, "items", "amount");
        dataset.getParams().add(param("numbers", "DECIMAL_ARRAY", List.of("12345678901234567890.123456789", "0")));
        var saved = fixture.facade.doSave(definition);
        var captor = ArgumentCaptor.forClass(List.class);
        verify(fixture.params).saveSnapshot(anyCollection(), captor.capture());
        var row = (SysReportDatasetParam) captor.getValue().get(0);
        assertThat(row.getDefaultValue()).isEqualTo("[\"12345678901234567890.123456789\",\"0\"]");
        fixture.stored(saved); when(fixture.params.listByOwners(anyCollection())).thenReturn(List.of(row));
        assertThat(fixture.facade.doGetById(saved.getSysReportId()).getDatasets().get(0).getParams().get(0).getDefaultValue())
                .isEqualTo(List.of(new BigDecimal("12345678901234567890.123456789"), BigDecimal.ZERO));
        var copy = fixture.templates.doCopy(new Copy(saved.getSysReportId(), saved.getVersion(), "ARRAY_COPY", "数组副本"));
        assertThat(copy.getDatasets().get(0).getSysReportDatasetId()).isNotEqualTo(dataset.getSysReportDatasetId());
        assertThat(copy.getDatasets().get(0).getParams().get(0).getDefaultValue())
                .isEqualTo(List.of(new BigDecimal("12345678901234567890.123456789"), BigDecimal.ZERO));
    }
}
