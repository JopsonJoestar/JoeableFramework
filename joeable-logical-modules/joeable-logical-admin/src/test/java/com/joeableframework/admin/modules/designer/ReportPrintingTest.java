package com.joeableframework.admin.modules.designer;

import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPagination.Span;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPrintRequest;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPrintRequest.Binding;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.*;
import com.joeableframework.admin.modules.designer.dto.record.Snapshot;
import com.joeableframework.admin.modules.designer.engine.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import com.joeableframework.admin.modules.designer.application.*;
import com.joeableframework.admin.modules.designer.domain.model.PageLayout;
import com.joeableframework.admin.modules.designer.export.ReportPdfExporter;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.mockito.Mockito;
import java.nio.file.*;
import java.security.KeyPairGenerator;
import java.util.*;
import static com.joeableframework.admin.modules.designer.ReportEngineTest.*;
import static org.assertj.core.api.Assertions.*;

class ReportPrintingTest {
    final ReportDefinitionValidator validator = new ReportDefinitionValidator(new ReportExpressions());
    final ReportEngine engine = new ReportEngine(new ReportExpressions(), validator);

    @Test void trimsOnlyUnusedTailAndRetainsZeroFalseAndBlankBindings() {
        var d = template(); var s = d.getSheets().get(0); s.setRowCount(40);
        cell(s, 0, 0, 0); cell(s, 1, 1, false);
        var ds = dataset(d, "data", "name"); var bound = bind(s, 3, 2, ds, 0); bound.getStyle().setBorder(false);
        var report = engine.expand("run", d, Map.of(ds.getSysReportDatasetId(), List.of()), Map.of());
        var range = report.pagination().get(s.getSysReportSheetId()).range();
        assertThat(range.getStartRow()).isZero(); assertThat(range.getEndRow()).isEqualTo(3); assertThat(range.getEndColumn()).isEqualTo(2);
        assertThat(report.sheets().get(0).getRowCount()).isEqualTo(40);
    }

    @Test void paddingModesUseRecordsAndNeverChangeAggregates() {
        for (String mode : List.of("MINIMUM", "MULTIPLE")) for (int count : List.of(0, 1, 9, 10, 11, 20)) {
            var d = template(); var s = d.getSheets().get(0); var ds = dataset(d, "items", "amount");
            var region = region(s, ds, 1, 2, "DETAIL"); region.setPaddingMode(mode); region.setPaddingCount(10);
            bind(s, 1, 0, ds, 0); cell(s, 2, 0, "件");
            cell(s, 3, 0, "").setExpression("COUNT(data.items.amount)");
            List<Map<String,Object>> data = new ArrayList<>(); for (int i=0;i<count;i++) data.add(Map.of("amount", i));
            var report = engine.expand("run", d, Map.of(ds.getSysReportDatasetId(), data), Map.of());
            var output = report.sheets().get(0);
            int expected = "MINIMUM".equals(mode) ? Math.max(count,10) : Math.max(1,(count+9)/10)*10;
            assertThat(at(output, 1 + expected*2, 0)).isEqualTo(Integer.toString(count));
            assertThat(output.getCells().stream().filter(c -> c.getId().startsWith("padding:")).count()).isEqualTo((expected-count)*2L);
            if (count < expected) { assertThat(at(output,1+count*2,0)).isEqualTo(""); assertThat(at(output,2+count*2,0)).isEqualTo("件"); }
            assertThat(data).hasSize(count);
        }
    }

    @Test void manualRangeFooterAndBreaksFollowExpansion() {
        var d=template(); var s=d.getSheets().get(0); var ds=dataset(d,"items","name");
        region(s,ds,1,1,"DETAIL"); bind(s,1,0,ds,0); cell(s,3,0,"签字");
        s.getPrint().setRangeMode("MANUAL"); s.getPrint().setRange(range(0,3,0,3));
        s.getPrint().setFixedFooter(range(3,3,0,3)); s.getPrint().setPageBreakBeforeRows(List.of(2));
        var output=engine.expand("run",d,Map.of(ds.getSysReportDatasetId(),List.of(Map.of("name","甲"),Map.of("name","乙"))),Map.of());
        var metadata=output.pagination().get(s.getSysReportSheetId());
        assertThat(metadata.range().getEndRow()).isEqualTo(4); assertThat(metadata.footerStartRow()).isEqualTo(4);
        assertThat(metadata.breakBeforeRows()).containsExactly(3);
        assertThat(metadata.blocks()).hasSize(2);
    }

    @Test void invalidBoundariesAndUnsupportedPaddingAreRejected() {
        var d=template(); var s=d.getSheets().get(0); var ds=dataset(d,"items","name");
        var region=region(s,ds,1,2,"DETAIL");
        s.getPrint().setRangeMode("MANUAL"); s.getPrint().setRange(range(0,1,0,3));
        assertThatThrownBy(()->validator.validate(d)).hasMessageContaining("截断动态区域");
        s.getPrint().setRange(range(0,4,0,3)); s.getPrint().setPageBreakBeforeRows(List.of(2));
        assertThatThrownBy(()->validator.validate(d)).hasMessageContaining("动态区域内部");
        s.getPrint().setPageBreakBeforeRows(List.of()); region.setDirection("COLUMNS"); region.setPaddingMode("MULTIPLE");
        assertThatThrownBy(()->validator.validate(d)).hasMessageContaining("纵向明细");
    }

    @Test void emptySheetHasNoPrintRangeAndBackgroundRemainsPrintable() {
        var d=template(); var s=d.getSheets().get(0);
        assertThat(engine.expand("run",d,Map.of(),Map.of()).pagination().get(s.getSysReportSheetId()).range()).isNull();
        s.getPrint().setRangeMode("MANUAL");s.getPrint().setRange(range(0,4,0,3));
        assertThat(engine.expand("run",d,Map.of(),Map.of()).pagination().get(s.getSysReportSheetId()).range()).isNull();
        cell(s,0,0,"").getStyle().setBorder(false);
        assertThat(engine.expand("run",d,Map.of(),Map.of()).pagination().get(s.getSysReportSheetId()).range()).isNull();
        s.getPrint().setBackgroundFileId(id());
        assertThat(engine.expand("run",d,Map.of(),Map.of()).pagination().get(s.getSysReportSheetId()).range()).isNull();
    }

    @Test void expandedRegionsRemainPrintableWithoutVisibleCellValues() {
        var d=template();var s=d.getSheets().get(0);var ds=dataset(d,"items","name");
        region(s,ds,1,1,"DETAIL");
        var report=engine.expand("run",d,Map.of(ds.getSysReportDatasetId(),List.of(Map.of("name","甲"))),Map.of());
        assertThat(report.pagination().get(s.getSysReportSheetId()).range().getEndRow()).isEqualTo(1);
        assertThat(report.pagination().get(s.getSysReportSheetId()).range().getEndColumn()).isEqualTo(3);
    }

    @Test void nestedPaddingPreservesMergesAndSkipsDynamicImages() {
        var d=template();var s=d.getSheets().get(0);var masters=dataset(d,"orders","id");var details=dataset(d,"lines","orderId","name");
        var parent=region(s,masters,0,2,"DETAIL");var child=region(s,details,1,1,"DETAIL");child.setParentId(parent.getId());
        child.setPaddingMode("MINIMUM");child.setPaddingCount(2);
        var relation=new Link();relation.setSysReportLinkId(id());relation.setLinkName("主子关联");relation.setLinkType("DATASET_RELATION");
        relation.setConfig(Map.of("sourceDatasetId",masters.getSysReportDatasetId(),"sourceFieldId",masters.getFields().get(0).getSysReportDatasetFieldId(),"targetDatasetId",details.getSysReportDatasetId(),"targetFieldId",details.getFields().get(0).getSysReportDatasetFieldId()));
        d.getLinks().add(relation);child.setRelationId(relation.getSysReportLinkId());
        bind(s,0,0,masters,0);bind(s,1,1,details,1);s.getMerges().add(range(1,1,1,2));
        var layer=new Layer();layer.setId(id());layer.setType("BARCODE");layer.setAnchorRow(1);layer.setExpression("row.name");s.getLayers().add(layer);
        var records=List.<Map<String,Object>>of(Map.of("orderId",1,"name","甲"));
        var output=engine.expand("run",d,Map.of(masters.getSysReportDatasetId(),List.of(Map.of("id",1),Map.of("id",2)),details.getSysReportDatasetId(),records),Map.of()).sheets().get(0);
        assertThat(output.getCells().stream().filter(c->c.getId().startsWith("padding:"))).hasSize(3);
        assertThat(output.getMerges()).hasSize(4);assertThat(output.getLayers()).hasSize(1);assertThat(records).hasSize(1);
        child.setPaddingCount(10001);
        assertThatThrownBy(()->validator.validate(d)).hasMessageContaining("补空行条数");
    }

    @Test void groupBreaksAndHeadingBlocksAreTrustedRuntimeMetadata() {
        var d=template();var s=d.getSheets().get(0);var ds=dataset(d,"items","group","name");
        var group=region(s,ds,0,2,"GROUP");group.setHeaderRows(1);group.setFooterRows(1);group.setGroupFieldIds(List.of(ds.getFields().get(0).getSysReportDatasetFieldId()));group.setPageBreakPerGroup(true);
        bind(s,0,0,ds,0);bind(s,1,0,ds,1);cell(s,2,0,"组尾");
        var report=engine.expand("run",d,Map.of(ds.getSysReportDatasetId(),List.of(Map.of("group","A","name","甲"),Map.of("group","A","name","乙"),Map.of("group","B","name","丙"))),Map.of());
        var metadata=report.pagination().get(s.getSysReportSheetId());
        assertThat(metadata.breakBeforeRows()).containsExactly(0,4);
        assertThat(metadata.blocks()).contains(new Span(0,1,0,3),new Span(2,3,0,3));
    }

    @Test void writesUnifiedPrintingFixtureAndRoundTripsSettings() throws Exception {
        var d=template(); var s=d.getSheets().get(0); s.setColumnCount(12);
        for(int c=0;c<12;c++) s.getColumnWidths().put(c,15.0);
        var ds=dataset(d,"items","name","amount");
        cell(s,0,0,"出入库交接单"); cell(s,0,11,"数量");
        s.getMerges().add(range(0,0,0,10));
        var detail=region(s,ds,1,2,"DETAIL");detail.setEndColumn(11);detail.setPaddingMode("MULTIPLE");detail.setPaddingCount(10);
        bind(s,1,0,ds,0);bind(s,1,11,ds,1);cell(s,2,0,"件");
        cell(s,3,0,"合计");cell(s,3,11,"").setExpression("SUM(data.items.amount)");cell(s,4,0,"制单人签字");
        s.getMerges().add(range(4,4,0,10));
        s.getPrint().setRepeatHeaderRows(1);s.getPrint().setFixedFooter(range(3,4,0,11));
        List<Map<String,Object>> data=new ArrayList<>();for(int i=0;i<11;i++)data.add(Map.of("name","货物 "+i,"amount",i));
        var json=ReportJson.createMapper();
        var copy=json.readValue(json.writeValueAsString(d),ReportDefinition.class);
        assertThat(copy).usingRecursiveComparison().isEqualTo(d);
        var report=engine.expand(id(),copy,Map.of(ds.getSysReportDatasetId(),data),Map.of());
        var path=Path.of("target/designer-verification/printing-snapshot.json");Files.createDirectories(path.getParent());
        Files.writeString(path,json.writeValueAsString(new Snapshot(3,"printing-test",null,null,copy,report,Map.of())));
    }



    static Merge range(int first,int last,int left,int right) {
        var r=new Merge();r.setStartRow(first);r.setEndRow(last);r.setStartColumn(left);r.setEndColumn(right);return r;
    }
}
