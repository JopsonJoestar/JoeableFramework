package com.joeableframework.admin.modules.designer;

import com.joeableframework.admin.modules.designer.application.*;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportFontInfo;
import com.joeableframework.admin.modules.designer.domain.model.*;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.*;
import com.joeableframework.admin.modules.designer.dto.record.Snapshot;
import com.joeableframework.admin.modules.designer.engine.*;
import com.joeableframework.admin.modules.designer.export.ReportPdfExporter;
import com.joeableframework.core.exception.BusinessException;
import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.springframework.test.util.ReflectionTestUtils;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.file.*;
import java.text.DecimalFormat;
import java.util.*;
import java.util.stream.Collectors;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportFontsTest {
    @Test void catalogPreservesDefaultAndExplainsMissingFilesWithoutPaths() {
        var fonts = new ReportFonts("");
        assertThat(fonts.catalog()).hasSize(24);
        assertThat(fonts.catalog().stream().filter(ReportFontInfo::available)).hasSize(7);
        assertThat(fonts.catalog().stream().filter(ReportFontInfo::available).mapToInt(f -> f.faces().size()).sum()).isEqualTo(26);
        assertThat((Map<?, ?>) ReflectionTestUtils.getField(fonts, "cache")).isEmpty();
        assertThat(fonts.bytes(ReportFonts.DEFAULT, false, false, null)).isNotEmpty();
        assertThatThrownBy(() -> fonts.face("../../Windows", false, false)).isInstanceOf(BusinessException.class).hasMessageContaining("不支持");
        assertThatThrownBy(() -> fonts.face("FangSong", false, false)).isInstanceOf(BusinessException.class).hasMessageContaining("缺失");
        assertThatThrownBy(() -> fonts.face("WenYuan Sans SC", false, false)).hasMessageContaining("不支持");
        assertThatThrownBy(() -> fonts.bytes(ReportFonts.DEFAULT, false, false, "changed")).hasMessageContaining("已更新");
        var style = new Style();
        assertThatThrownBy(() -> fonts.runs("\uDBFF\uDFFF", style)).hasMessageContaining("缺少字符");
    }

    @Test void formatsCurrencyScientificAndIndependentTimeWithoutChangingRawValues() {
        var expressions = new ReportExpressions(); var engine = new ReportEngine(expressions, new ReportDefinitionValidator(expressions));
        var definition = ReportEngineTest.template(); var sheet = definition.getSheets().get(0);
        String[] patterns = {"'¥'#,##0.00", "'$'#,##0.00", "'€'#,##0.00", "0.00E0", "date:HH:mm:ss", "date:yyyy年MM月dd日", "date:yyyy-MM-dd HH:mm:ss"};
        String[] values = {"1234.565", "-1234.565", "0.005", "123456", "10:11:12", "2026-10-15", "2026-10-15"};
        sheet.setRowCount(patterns.length);
        for (int row=0;row<patterns.length;row++) ReportEngineTest.cell(sheet,row,0,values[row]).getStyle().setFormat(patterns[row]);
        var result=engine.expand(ReportEngineTest.id(),definition,Map.of(),Map.of());
        assertThat(result.sheets().get(0).getCells()).extracting(Cell::getValue).containsExactly("¥1,234.56", "-$1,234.56", "€0.00", "1.23E5", "10:11:12", "2026年10月15日", "2026-10-15 00:00:00");
        assertThat(sheet.getCells()).extracting(Cell::getValue).containsExactly((Object[]) values);
    }

    @Test void preservesExistingCustomFormatterLocale() {
        var definition=ReportEngineTest.template();var cell=ReportEngineTest.cell(definition.getSheets().get(0),0,0,"1234.56");
        String pattern="¤#,##0.0000";cell.getStyle().setFormat(pattern);
        var expressions=new ReportExpressions();var engine=new ReportEngine(expressions,new ReportDefinitionValidator(expressions));
        assertThat(engine.expand(ReportEngineTest.id(),definition,Map.of(),Map.of()).sheets().get(0).getCells().get(0).getValue())
                .isEqualTo(new DecimalFormat(pattern).format(new BigDecimal("1234.56")));
    }
}
