package com.joeableframework.admin.modules.designer;
import tools.jackson.databind.ObjectMapper;
import com.joeableframework.admin.modules.designer.application.*;
import com.joeableframework.admin.modules.designer.application.ReportFonts;
import com.joeableframework.admin.modules.designer.application.ReportJson;
import com.joeableframework.admin.modules.designer.domain.model.*;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.*;
import com.joeableframework.admin.modules.designer.dto.record.Snapshot;
import com.joeableframework.admin.modules.designer.engine.*;
import com.joeableframework.admin.modules.designer.export.ReportPdfExporter;
import com.joeableframework.core.exception.BusinessException;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import javax.imageio.ImageIO;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class ReportOutputTest {
 @Test void writesMixedPaperBrowserFixture() throws Exception {
 var definition=ReportEngineTest.template();definition.setReportName("常用纸型验收");definition.getSheets().clear();
 double[][] sizes={{210,297},{148,210},{100,150},{100,100},{133.7,204.1},{297,210}};
 String[] names={"A4","A5","100×150","100×100","自定义","A4 横向"};
 for(int index=0;index<sizes.length;index++){
 var sheet=new Sheet();sheet.setSysReportSheetId(id());sheet.setSheetName(names[index]);sheet.setRowCount(2);sheet.setColumnCount(2);
 var print=sheet.getPrint();print.setPaper(index==0||index==5?"A4":index==1?"A5":"自定义");print.setWidth(sizes[index][0]);print.setHeight(sizes[index][1]);
 print.setMarginTop(index==0?3:0);print.setMarginRight(index==0?4:0);print.setMarginBottom(index==0?5:0);print.setMarginLeft(index==0?6:0);print.setFooter("");print.setFitWidth(false);print.setScale(index==2?.75:1);
 ReportEngineTest.cell(sheet,0,0,"纸型验收 "+names[index]);ReportEngineTest.cell(sheet,1,0,"中文内容与完整输出");definition.getSheets().add(sheet);
 }
 var dataset=ReportEngineTest.dataset(definition,"query","name");var param=new Param();param.setSysReportDatasetParamId(id());param.setParamCode("keyword");param.setParamName("关键字");param.setQueryVisible(true);param.setDefaultValue("中文");dataset.getParams().add(param);
 var report=engine.expand(id(),definition,Map.of(dataset.getSysReportDatasetId(),List.of()),Map.of());var output=Path.of("target/designer-verification");Files.createDirectories(output);
 Files.writeString(output.resolve("paper-snapshot.json"),ReportJson.createMapper().writeValueAsString(new Snapshot(1, "fixture-user", null, null,definition,report, Map.of())));
 }
 final ObjectMapper json=tools.jackson.databind.json.JsonMapper.builder().build();final ReportExpressions expressions=new ReportExpressions();final ReportDefinitionValidator validator=new ReportDefinitionValidator(expressions);final ReportEngine engine=new ReportEngine(expressions,validator);final ReportPdfExporter exporter=new ReportPdfExporter(mock(ReportFiles.class),new ReportFonts(""));
 static String id(){return ReportEngineTest.id();}
 Snapshot snapshot(){var d=ReportEngineTest.template();var s=d.getSheets().get(0);s.setRowCount(2);s.setColumnCount(2);ReportEngineTest.cell(s,0,0,"中文报表验收");var c=ReportEngineTest.cell(s,1,0,"金额 0.30");c.getStyle().setBold(true);s.getPrint().setRepeatHeaderRows(1);return new Snapshot(1, "user", null, null,d,engine.expand(id(),d,Map.of(),Map.of()), Map.of());}
 PageLayout layout(Snapshot snapshot){var result=new PageLayout();result.setRunId(snapshot.report().runId());var sheet=snapshot.report().sheets().get(0);var p=new PageLayout.Page();p.setSheetId(sheet.getSysReportSheetId());p.setWidth(210);p.setHeight(297);for(var c:sheet.getCells()){var i=new PageLayout.Item();i.setElementId(c.getId());i.setX(10);i.setY(10+c.getRow()*10);i.setWidth(60);i.setHeight(10);i.setLines(List.of(c.getValue().toString()));p.getItems().add(i);}result.getPages().add(p);return result;}
 @Test void pdfEmbedsChineseExtractableTextAndPhysicalPageSize() throws Exception {var s=snapshot();var l=layout(s);l.getPages().add(json.convertValue(l.getPages().get(0),PageLayout.Page.class));l.getPages().get(1).getItems().remove(1);byte[] pdf=exporter.export(s,l);try(var reader=new PdfReader(pdf)){assertThat(reader.getNumberOfPages()).isEqualTo(2);assertThat(reader.getPageSize(1).getWidth()).isCloseTo(595.28f,within(0.1f));var text=new PdfTextExtractor(reader);assertThat(text.getTextFromPage(1)).contains("中文报表验收","金额 0.30","1/2");assertThat(text.getTextFromPage(2)).contains("中文报表验收","2/2");}Files.createDirectories(Path.of("target/designer-verification"));Files.write(Path.of("target/designer-verification/chinese-output.pdf"),pdf);}
 @Test void rejectsChangedBusinessValuesForeignElementsDuplicateAndMissingSheets(){var s=snapshot();var l=layout(s);l.getPages().get(0).getItems().get(0).setLines(List.of("伪造内容"));assertThatThrownBy(()->exporter.validate(s,l)).isInstanceOf(BusinessException.class).hasMessageContaining("可信运行结果");var foreign=layout(s);foreign.getPages().get(0).getItems().get(0).setElementId(id());assertThatThrownBy(()->exporter.validate(s,foreign)).isInstanceOf(BusinessException.class).hasMessageContaining("未知元素");var duplicate=layout(s);duplicate.getPages().add(json.convertValue(duplicate.getPages().get(0),PageLayout.Page.class));assertThatThrownBy(()->exporter.validate(s,duplicate)).isInstanceOf(BusinessException.class).hasMessageContaining("普通元素");var missing=layout(s);missing.getPages().get(0).getItems().clear();assertThatThrownBy(()->exporter.validate(s,missing)).isInstanceOf(BusinessException.class).hasMessageContaining("缺少单元格");}
 @Test void rejectsMissingRunIdInvalidScaleAndOutOfBounds(){var s=snapshot();var l=layout(s);l.setRunId(null);assertThatThrownBy(()->exporter.validate(s,l)).isInstanceOf(BusinessException.class);var scale=layout(s);scale.getPages().get(0).setScale(2);assertThatThrownBy(()->exporter.validate(s,scale)).isInstanceOf(BusinessException.class).hasMessageContaining("缩放");var bad=layout(s);bad.getPages().get(0).getItems().get(0).setX(Double.NaN);assertThatThrownBy(()->exporter.validate(s,bad)).isInstanceOf(BusinessException.class).hasMessageContaining("坐标");}
 @Test void writesCombinedBrowserFixtureFromRealEngine() throws Exception {
 var d=ReportEngineTest.template();d.setReportName("中文验收报表");var sheet=d.getSheets().get(0);sheet.setRowCount(55);sheet.setColumnCount(4);sheet.getPrint().setRepeatHeaderRows(1);sheet.getPrint().setHeader("中文统一输出验收");
 for(int row=0;row<55;row++)ReportEngineTest.cell(sheet,row,0,row==0?"中文表单":"第 "+row+" 行验收");
 var merge=new Merge();merge.setStartRow(0);merge.setEndRow(0);merge.setStartColumn(0);merge.setEndColumn(3);sheet.getMerges().add(merge);
 sheet.getCells().get(5).setValue("中文长文本需要按相同字体准确换行，保留空格  与数字 123.45，预览、PDF 和打印共享同一布局。");
 var style=sheet.getCells().get(1).getStyle();style.setStrike(true);style.setUnderline(true);var edge=new BorderLine();edge.setStyle("dashed");edge.setColor("#ef4444");style.setBorders(Map.of("bottom",edge));
 sheet.getCells().get(6).setValue("关闭换行的长文字按单元格裁剪，但 PDF 仍保留全部中文内容。");sheet.getCells().get(6).getStyle().setWrap(false);
 var ds=ReportEngineTest.dataset(d,"chart","name","amount");var chart=new Layer();chart.setId(id());chart.setType("CHART");chart.setAnchorRow(12);chart.setAnchorColumn(2);chart.setWidth(40);chart.setHeight(25);chart.setDatasetId(ds.getSysReportDatasetId());chart.setCategoryFieldId(ds.getFields().get(0).getSysReportDatasetFieldId());chart.setValueFieldId(ds.getFields().get(1).getSysReportDatasetFieldId());sheet.getLayers().add(chart);
 var qr=new Layer();qr.setId(id());qr.setType("BARCODE");qr.setText("中文单据001");qr.setAnchorRow(2);qr.setAnchorColumn(2);qr.setWidth(18);qr.setHeight(18);sheet.getLayers().add(qr);
 var image=new Layer();image.setId(id());image.setType("IMAGE");image.setFileId(id());image.setAnchorRow(7);image.setAnchorColumn(2);image.setWidth(30);image.setHeight(15);sheet.getLayers().add(image);
 var picture=new BufferedImage(120,60,BufferedImage.TYPE_INT_RGB);var graphics=picture.createGraphics();graphics.setColor(new Color(219,234,254));graphics.fillRect(0,0,120,60);graphics.setColor(new Color(37,99,235));graphics.fillRect(10,10,100,40);graphics.dispose();var bytes=new ByteArrayOutputStream();ImageIO.write(picture,"PNG",bytes);
 var second=new Sheet();second.setSysReportSheetId(id());second.setSheetName("A5 附页");second.setRowCount(2);second.setColumnCount(3);second.getPrint().setPaper("A5");second.getPrint().setWidth(148);second.getPrint().setHeight(210);ReportEngineTest.cell(second,0,0,"不同纸张");d.getSheets().add(second);
 var report=engine.expand(id(),d,Map.of(ds.getSysReportDatasetId(),List.of(Map.of("name","甲","amount",12),Map.of("name","乙","amount",18))),Map.of());
 var output=Path.of("target/designer-verification");Files.createDirectories(output);Files.writeString(output.resolve("browser-snapshot.json"),ReportJson.createMapper().writeValueAsString(new Snapshot(1, "fixture-user", null, null,d,report, Map.of())));Files.write(output.resolve("fixture-image.png"),bytes.toByteArray());
 }

}
