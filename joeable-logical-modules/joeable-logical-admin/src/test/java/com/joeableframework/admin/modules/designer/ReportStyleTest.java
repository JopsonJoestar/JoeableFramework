package com.joeableframework.admin.modules.designer;

import com.joeableframework.admin.modules.designer.application.ReportJson;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.BorderLine;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.Style;
import com.joeableframework.admin.modules.designer.dto.record.Snapshot;
import com.joeableframework.core.exception.BusinessException;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;

class ReportStyleTest {
    private final ReportOutputTest output = new ReportOutputTest();

    @Test void numberFormatPreservesBlankAndTextCellsInTheSameRange() {
        var definition = ReportEngineTest.template();
        var sheet = definition.getSheets().get(0);
        Object[] values = {null, "", " \t", "金额", "12.035", 12};
        for (int index = 0; index < values.length; index++) {
            ReportEngineTest.cell(sheet, index / 4, index % 4, values[index]).getStyle().setFormat("0.00");
        }
        var decimal = ReportEngineTest.cell(sheet, 1, 2, "");
        decimal.setExpression("12345678901234567890.005");
        decimal.getStyle().setFormat("0.00");
        var result = output.engine.expand(ReportEngineTest.id(), definition, Map.of(), Map.of());
        assertThat(result.sheets().get(0).getCells()).extracting(cell -> cell.getValue())
                .containsExactly("", "", " \t", "金额", "12.04", "12.00", "12345678901234567890.00");
    }

    @Test void invalidNumberPatternsAndDateValuesStillFail() {
        var definition = output.snapshot().definition();
        var cell = definition.getSheets().get(0).getCells().get(0);
        cell.getStyle().setFormat("0.0.0");
        for (Object value : new Object[]{"金额", "", 12}) {
            cell.setValue(value);
            assertThatThrownBy(() -> output.engine.expand(ReportOutputTest.id(), definition, Map.of(), Map.of()))
                    .isInstanceOf(BusinessException.class).hasMessageContaining("格式");
        }
        cell.getStyle().setFormat("date:yyyy-MM-dd");
        cell.setValue("非日期");
        assertThatThrownBy(() -> output.engine.expand(ReportOutputTest.id(), definition, Map.of(), Map.of()))
                .isInstanceOf(BusinessException.class).hasMessageContaining("格式");
    }

    @Test void moneyFormatUsesTheSameHalfEvenRuleAsTheEditor() {
        var definition = output.snapshot().definition();
        var cell = definition.getSheets().get(0).getCells().get(0);
        cell.getStyle().setFormat("0.00");
        for (var example : Map.of("0.025", "0.02", "0.035", "0.04", "-0.001", "-0.00", "12345678901234567890.005", "12345678901234567890.00").entrySet()) {
            cell.setValue(example.getKey());
            var report = output.engine.expand(ReportOutputTest.id(), definition, Map.of(), Map.of());
            assertThat(report.sheets().get(0).getCells().get(0).getValue()).isEqualTo(example.getValue());
        }
    }

    @Test void oldStyleKeepsWrapAndLegacyBorderDefaults() throws Exception {
        Style style = ReportJson.createMapper().readValue("{\"border\":false,\"underline\":true}", Style.class);
        assertThat(style.isWrap()).isTrue();
        assertThat(style.isStrike()).isFalse();
        assertThat(style.getBorders()).isNull();
        assertThat(style.isBorder()).isFalse();
    }

    @Test void validatesEdgesAndPreservesStylesThroughEngineAndJson() throws Exception {
        var definition = output.snapshot().definition();
        var cell = definition.getSheets().get(0).getCells().get(0);
        BorderLine line = new BorderLine(); line.setStyle("dashed"); line.setColor("#ff0000");
        cell.getStyle().setBorders(Map.of("bottom", line)); cell.getStyle().setBorder(false);
        cell.getStyle().setWrap(false); cell.getStyle().setStrike(true);
        output.validator.validate(definition);
        assertThat(cell.getStyle().isBorder()).isTrue();
        var copy = ReportJson.createMapper().readValue(ReportJson.createMapper().writeValueAsBytes(definition), definition.getClass());
        var report = output.engine.expand(ReportOutputTest.id(), copy, Map.of(), Map.of());
        var style = report.sheets().get(0).getCells().get(0).getStyle();
        assertThat(style.getBorders().get("bottom").getColor()).isEqualTo("#ff0000");
        assertThat(style.isWrap()).isFalse(); assertThat(style.isStrike()).isTrue();
        line.setStyle("unknown");
        assertThatThrownBy(() -> output.validator.validate(definition)).isInstanceOf(BusinessException.class).hasMessageContaining("边框线型");
    }

    @Test void pdfDrawsColoredDashedAndDoubleBordersWithExtractableClippedText() throws Exception {
        var definition = output.snapshot().definition();
        var cell = definition.getSheets().get(0).getCells().get(0);
        BorderLine dashed = new BorderLine(); dashed.setStyle("dashed"); dashed.setColor("#ff0000");
        BorderLine doubleLine = new BorderLine(); doubleLine.setStyle("double"); doubleLine.setColor("#0000ff");
        cell.getStyle().setBorders(Map.of("bottom", dashed, "left", doubleLine));
        cell.getStyle().setWrap(false); cell.getStyle().setStrike(true); cell.getStyle().setUnderline(true);
        cell.setValue("中文样式验收：关闭换行后完整文字仍然保留且可以提取".repeat(3));
        var snapshot = new Snapshot(1, "user", null, null, definition, output.engine.expand(ReportOutputTest.id(), definition, Map.of(), Map.of()), Map.of());
        byte[] pdf = output.exporter.export(snapshot, output.layout(snapshot));
        try (PdfReader reader = new PdfReader(pdf)) {
            assertThat(new PdfTextExtractor(reader).getTextFromPage(1)).contains(cell.getValue().toString());
            String commands = new String(reader.getPageContent(1), StandardCharsets.ISO_8859_1);
            assertThat(commands).contains("1 0 0 RG", "0 0 1 RG", "[3 2] 0 d", "W");
        }
        Files.createDirectories(Path.of("target/designer-verification"));
        Files.write(Path.of("target/designer-verification/styled-output.pdf"), pdf);
    }
}
