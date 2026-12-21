package com.joeableframework.admin.modules.designer;

import com.joeableframework.admin.modules.designer.application.ReportFiles;
import com.joeableframework.admin.modules.designer.application.ReportFonts;
import com.joeableframework.admin.modules.designer.application.ReportJson;
import com.joeableframework.admin.modules.designer.application.ReportPrintPackages;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPrintRequest;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPrintRequest.Binding;
import com.joeableframework.admin.modules.designer.domain.model.PageLayout;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.*;
import com.joeableframework.admin.modules.designer.dto.record.Snapshot;
import com.joeableframework.admin.modules.designer.engine.*;
import com.joeableframework.admin.modules.designer.export.ReportPdfExporter;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.util.*;
import javax.imageio.ImageIO;
import static com.joeableframework.admin.modules.designer.ReportEngineTest.*;
import static org.assertj.core.api.Assertions.*;

class ReportBasicsTest {
    final ReportDefinitionValidator validator=new ReportDefinitionValidator(new ReportExpressions());
    final ReportEngine engine=new ReportEngine(new ReportExpressions(),validator);
    @Test void moneyFormattingKeepsValuesAndHalfEvenRounding() {
        var d=template();var s=d.getSheets().get(0);var amount=cell(s,0,0,"123.45");amount.getStyle().setFormat("CNY_UPPER");
        cell(s,0,1,"").setExpression("SUM(cells['"+amount.getId()+"'])");
        var output=engine.expand("run",d,Map.of(),Map.of()).sheets().get(0);
        assertThat(at(output,0,0)).isEqualTo("壹佰贰拾叁元肆角伍分");assertThat(at(output,0,1)).isEqualTo("123.45");
        for(var sample:Map.of("0","零元整","-10.01","负壹拾元零壹分","100010001","壹亿零壹万零壹元整","1.005","壹元整","1.015","壹元零贰分").entrySet()){
            amount.setValue(sample.getKey());assertThat(at(engine.expand("run",d,Map.of(),Map.of()).sheets().get(0),0,0)).isEqualTo(sample.getValue());
        }
        amount.setValue("1000000000000");assertThatThrownBy(()->engine.expand("run",d,Map.of(),Map.of())).hasMessageContaining("格式");
    }
    @Test void recordNumbersPaddingAndConditionalHidingDoNotChangeAggregates() {
        var d=template();var s=d.getSheets().get(0);var ds=dataset(d,"items","amount");var detail=region(s,ds,1,1,"DETAIL");detail.setPaddingMode("MINIMUM");detail.setPaddingCount(4);
        cell(s,1,0,"").setExpression("ROWNO()");bind(s,1,1,ds,0);cell(s,3,0,"").setExpression("SUM(data.items.amount)");
        s.getRowHiddenExpressions().put(1,"row.amount < 0");
        var data=Map.of(ds.getSysReportDatasetId(),List.<Map<String,Object>>of(Map.of("amount",1),Map.of("amount",-2),Map.of("amount",3)));
        var output=engine.expand("run",d,data,Map.of()).sheets().get(0);
        assertThat(at(output,1,0)).isEqualTo("1");assertThat(at(output,2,0)).isEqualTo("3");assertThat(at(output,3,0)).isEqualTo("");assertThat(at(output,5,0)).isEqualTo("2");
        cell(s,0,0,"").setExpression("ROWNO()");assertThatThrownBy(()->validator.validate(d)).hasMessageContaining("序号只能");
    }
    @Test void hidesContentWithoutLosingComputationsAndRejectsSplitMerges() {
        var d=template();var s=d.getSheets().get(0);var hidden=cell(s,0,0,5);hidden.setHiddenExpression("value > 0");
        cell(s,1,0,"").setExpression("SUM(cells['"+hidden.getId()+"'])");
        var output=engine.expand("run",d,Map.of(),Map.of()).sheets().get(0);assertThat(at(output,0,0)).isEqualTo("");assertThat(at(output,1,0)).isEqualTo("5");
        s.getMerges().add(ReportPrintingTest.range(0,1,0,0));s.getHiddenRows().put(0,true);
        assertThatThrownBy(()->engine.expand("run",d,Map.of(),Map.of())).hasMessageContaining("截断合并");
        s.getMerges().clear();s.getPrint().setRepeatHeaderRows(1);s.getPrint().setRange(ReportPrintingTest.range(2,4,0,3));
        assertThatThrownBy(()->engine.expand("run",d,Map.of(),Map.of())).hasMessageContaining("表头");
    }
    @Test void adjacentEqualValuesUseRawTypesKeepEncounterOrderAndExcludePadding() {
        var d=template();var s=d.getSheets().get(0);var ds=dataset(d,"items","name");var r=region(s,ds,1,2,"DETAIL");r.setPaddingMode("MINIMUM");r.setPaddingCount(5);
        var label=bind(s,1,0,ds,0);var merge=new DynamicMerge();merge.setRegionId(r.getId());label.setDynamicMerge(merge);cell(s,1,1,"明细");
        var report=engine.expand("run",d,Map.of(ds.getSysReportDatasetId(),List.<Map<String,Object>>of(Map.of("name",0),Map.of("name",0),Map.of("name",false),Map.of("name",0))),Map.of());
        var spans=report.pagination().get(s.getSysReportSheetId()).dynamicMerges();assertThat(spans).hasSize(3);assertThat(spans.get(0).startRow()).isEqualTo(1);assertThat(spans.get(0).endRow()).isEqualTo(4);
        assertThat(spans.get(1).startRow()).isEqualTo(5);assertThat(spans.get(2).startRow()).isEqualTo(7);
        assertThat(report.sheets().get(0).getCells().stream().filter(c->c.getId().startsWith("padding:")&&c.getColumn()==0)).hasSize(1);
    }
    @Test void fixedLabelIncludesEmptyPaddedDetailAndNeverCreatesStaticLongMerge() {
        var d=template();var s=d.getSheets().get(0);var ds=dataset(d,"items","name");var r=region(s,ds,1,1,"DETAIL");r.setStartColumn(1);r.setPaddingMode("MINIMUM");r.setPaddingCount(10);
        var label=cell(s,1,0,"货物");var merge=new DynamicMerge();merge.setMode("REGION");merge.setRegionId(r.getId());label.setDynamicMerge(merge);bind(s,1,1,ds,0);
        var report=engine.expand("run",d,Map.of(ds.getSysReportDatasetId(),List.of()),Map.of());var span=report.pagination().get(s.getSysReportSheetId()).dynamicMerges().get(0);
        assertThat(span.startRow()).isEqualTo(1);assertThat(span.endRow()).isEqualTo(10);assertThat(report.sheets().get(0).getMerges()).isEmpty();
        cell(s,1,0,"冲突");assertThatThrownBy(()->validator.validate(d)).hasMessageContaining("坐标重复");
    }
    @Test void diagonalAndImageFitAreValidatedAndSerialized() {
        var d=template();var s=d.getSheets().get(0);var c=cell(s,0,0,"名称");var diagonal=new Diagonal();diagonal.setFirst("日期");diagonal.setSecond("名称");c.setDiagonal(diagonal);
        assertThat(at(engine.expand("run",d,Map.of(),Map.of()).sheets().get(0),0,0)).isEqualTo("日期\n名称");
        c.setExpression("1");assertThatThrownBy(()->validator.validate(d)).hasMessageContaining("斜线表头");
    }
    @Test void hiddenContentKeepsItsSpaceAndEmptyDetailRemovesOnlyItsFixedLabel() {
        var d=template();var s=d.getSheets().get(0);var hidden=cell(s,3,2,"占位");hidden.setHidden(true);hidden.getStyle().setBorder(false);
        var range=engine.expand("run",d,Map.of(),Map.of()).pagination().get(s.getSysReportSheetId()).range();assertThat(range.getEndRow()).isEqualTo(3);assertThat(range.getEndColumn()).isEqualTo(2);
        s.getCells().clear();var ds=dataset(d,"items","name");var region=region(s,ds,1,1,"DETAIL");region.setStartColumn(1);var label=cell(s,1,0,"固定标签");var merge=new DynamicMerge();merge.setMode("REGION");merge.setRegionId(region.getId());label.setDynamicMerge(merge);cell(s,2,0,"下一行");
        var report=engine.expand("run",d,Map.of(ds.getSysReportDatasetId(),List.of()),Map.of());assertThat(report.sheets().get(0).getCells()).hasSize(1);assertThat(at(report.sheets().get(0),1,0)).isEqualTo("下一行");assertThat(report.pagination().get(s.getSysReportSheetId()).dynamicMerges()).isEmpty();
    }
    @Test void moneyFormattingKeepsNullAndPaddedRecordsEmpty() {
        var d=template();var s=d.getSheets().get(0);var ds=dataset(d,"items","amount");var r=region(s,ds,1,1,"DETAIL");r.setPaddingMode("MINIMUM");r.setPaddingCount(10);bind(s,1,0,ds,0).getStyle().setFormat("CNY_UPPER");
        var output=engine.expand("run",d,Map.of(ds.getSysReportDatasetId(),List.of()),Map.of()).sheets().get(0);assertThat(output.getCells()).hasSize(10);assertThat(output.getCells()).allSatisfy(c->assertThat(c.getValue()).isEqualTo(""));
        Map<String,Object> row=new HashMap<>();row.put("amount",null);assertThat(at(engine.expand("run",d,Map.of(ds.getSysReportDatasetId(),List.of(row)),Map.of()).sheets().get(0),1,0)).isEqualTo("");
    }
    @Test void groupNumbersRestartAndHidingPrecedesBothMergeModes() {
        var d=template();var s=d.getSheets().get(0);var ds=dataset(d,"items","group","hide");var group=region(s,ds,0,2,"GROUP");group.setHeaderRows(1);group.setGroupFieldIds(List.of(ds.getFields().get(0).getSysReportDatasetFieldId()));var number=cell(s,1,0,"");number.setExpression("ROWNO()");
        var records=List.<Map<String,Object>>of(Map.of("group","A","hide",false),Map.of("group","A","hide",true),Map.of("group","B","hide",false));
        var output=engine.expand("run",d,Map.of(ds.getSysReportDatasetId(),records),Map.of());assertThat(output.sheets().get(0).getCells().stream().filter(c->c.getId().startsWith(number.getId()+":")).map(Cell::getValue)).containsExactly("1","2","1");
        s.getRegions().clear();s.getCells().clear();var detail=region(s,ds,1,1,"DETAIL");detail.setStartColumn(1);var value=bind(s,1,1,ds,0);var equal=new DynamicMerge();equal.setRegionId(detail.getId());value.setDynamicMerge(equal);
        var label=cell(s,1,0,"标签");var fixed=new DynamicMerge();fixed.setMode("REGION");fixed.setRegionId(detail.getId());label.setDynamicMerge(fixed);s.getRowHiddenExpressions().put(1,"row.hide");
        var same=List.<Map<String,Object>>of(Map.of("group","A","hide",true),Map.of("group","A","hide",false),Map.of("group","A","hide",false));
        var report=engine.expand("run",d,Map.of(ds.getSysReportDatasetId(),same),Map.of());var spans=report.pagination().get(s.getSysReportSheetId()).dynamicMerges();assertThat(spans).hasSize(2);assertThat(spans).allSatisfy(span->{assertThat(span.startRow()).isEqualTo(1);assertThat(span.endRow()).isEqualTo(2);});assertThat(at(report.sheets().get(0),1,0)).isEqualTo("标签");
    }
        @Test void writesBasicsOutputFixture() throws Exception {
        var d=template();var s=d.getSheets().get(0);s.setColumnCount(12);for(int c=0;c<12;c++)s.getColumnWidths().put(c,15.0);s.getRowHeights().put(0,14.0);
        cell(s,0,0,"明细交接单");s.getMerges().add(ReportPrintingTest.range(0,0,0,7));
        var diagonal=new Diagonal();diagonal.setFirst("数量");diagonal.setSecond("名称");cell(s,0,8,"").setDiagonal(diagonal);s.getMerges().add(ReportPrintingTest.range(0,0,8,10));
        var ds=dataset(d,"items","name","amount","group");var region=region(s,ds,1,2,"DETAIL");region.setStartColumn(1);region.setEndColumn(11);region.setPaddingMode("MULTIPLE");region.setPaddingCount(10);
        bind(s,1,1,ds,0);bind(s,1,11,ds,1);cell(s,2,1,"件");cell(s,1,2,"").setExpression("ROWNO()");
        var fixed=new DynamicMerge();fixed.setMode("REGION");fixed.setRegionId(region.getId());cell(s,1,0,"货物明细").setDynamicMerge(fixed);
        var equal=new DynamicMerge();equal.setMode("EQUAL");equal.setRegionId(region.getId());bind(s,1,3,ds,2).setDynamicMerge(equal);
        cell(s,3,0,"合计");cell(s,3,11,"").setExpression("SUM(data.items.amount)");cell(s,4,0,"签字");s.getPrint().setRepeatHeaderRows(1);s.getPrint().setFixedFooter(ReportPrintingTest.range(3,4,0,11));
        var layer=new Layer();layer.setId(id());layer.setType("IMAGE");layer.setAnchorRow(4);layer.setAnchorColumn(7);layer.setWidth(20);layer.setHeight(6);layer.setFileId(id());layer.setImageFit("COVER");s.getLayers().add(layer);
        List<Map<String,Object>> records=new ArrayList<>();for(int i=0;i<27;i++)records.add(Map.of("name","货物"+(i+1),"amount",i+1,"group",i<14?"A组":"B组"));
        var report=engine.expand(id(),d,Map.of(ds.getSysReportDatasetId(),records),Map.of());var json=ReportJson.createMapper();
        var directory=Path.of("target/designer-verification");Files.createDirectories(directory);
        Files.writeString(directory.resolve("basics-snapshot.json"),json.writeValueAsString(new Snapshot(3,"basics-test",null,null,d,report,Map.of())));
        var image=new BufferedImage(100,30,BufferedImage.TYPE_INT_RGB);var graphics=image.createGraphics();graphics.setColor(Color.BLUE);graphics.fillRect(0,0,100,30);graphics.dispose();var output=new ByteArrayOutputStream();ImageIO.write(image,"PNG",output);
        Files.writeString(directory.resolve("basics-images.json"),json.writeValueAsString(Map.of(layer.getFileId(),"data:image/png;base64,"+Base64.getEncoder().encodeToString(output.toByteArray()))));
    }

}
