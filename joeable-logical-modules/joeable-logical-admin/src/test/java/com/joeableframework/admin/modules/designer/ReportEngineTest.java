package com.joeableframework.admin.modules.designer;
import tools.jackson.databind.ObjectMapper;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.*;
import com.joeableframework.admin.modules.designer.engine.*;
import com.joeableframework.core.exception.BusinessException;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
class ReportEngineTest {
 final ObjectMapper json=tools.jackson.databind.json.JsonMapper.builder().build(); final ReportExpressions expressions=new ReportExpressions(); final ReportDefinitionValidator validator=new ReportDefinitionValidator(expressions);final ReportEngine engine=new ReportEngine(expressions,validator);
 @Test
 void referencesFollowTheRegionAndIgnoreQuotedText() {
     var original = template();
     var sales = dataset(original, "sales", "amount");
     dataset(original, "returns", "amount");
     var sheet = original.getSheets().get(0);
     region(sheet, sales, 1, 1, "DETAIL");
     var cell = cell(sheet, 1, 1, "");
     cell.setExpression("row.amount + SUM(group['amount'])");
     var next = json.convertValue(original, ReportDefinition.class);
     next.getDatasets().get(1).getFields().clear();
     validator.validateDatasetChanges(original, next);
     next.getDatasets().get(0).getFields().clear();
     assertThatThrownBy(() -> validator.validateDatasetChanges(original, next)).hasMessageContaining("字段仍被引用");
     var edited = next.getSheets().get(0).getCells().get(0);
     edited.setExpression("'row.amount and data.sales.amount'");
     validator.validateDatasetChanges(original, next);
     edited.setExpression("SUM(data['returns'].amount)");
     assertThatThrownBy(() -> validator.validateDatasetChanges(original, next)).hasMessageContaining("字段仍被引用");
 }
 static String id(){return UUID.randomUUID().toString().replace("-","");}
 static ReportDefinition template(){var d=new ReportDefinition();d.setSysReportId(id());d.setReportCode("test");d.setReportName("验收报表");var s=new Sheet();s.setSysReportSheetId(id());s.setSheetName("中文单据");s.setRowCount(5);s.setColumnCount(4);d.getSheets().add(s);return d;}
 static Dataset dataset(ReportDefinition d,String code,String... fields){var ds=new Dataset();ds.setSysReportDatasetId(id());ds.setDatasetCode(code);ds.setDatasetName(code);ds.setProviderCode("test.provider");for(String name:fields){var f=new Field();f.setSysReportDatasetFieldId(id());f.setFieldCode(name);f.setFieldName(name);ds.getFields().add(f);}d.getDatasets().add(ds);return ds;}
 static Cell cell(Sheet s,int row,int col,Object value){var c=new Cell();c.setId(id());c.setRow(row);c.setColumn(col);c.setValue(value);s.getCells().add(c);return c;}
 static Cell bind(Sheet s,int row,int col,Dataset d,int index){var c=cell(s,row,col,"");var b=new Binding();b.setDatasetId(d.getSysReportDatasetId());b.setFieldId(d.getFields().get(index).getSysReportDatasetFieldId());c.setBinding(b);return c;}
 static Region region(Sheet s,Dataset ds,int r0,int r1,String type){var r=new Region();r.setId(id());r.setDatasetId(ds.getSysReportDatasetId());r.setStartRow(r0);r.setEndRow(r1);r.setStartColumn(0);r.setEndColumn(3);r.setType(type);s.getRegions().add(r);return r;}
 Sheet run(ReportDefinition d,Dataset ds,List<Map<String,Object>> records){return engine.expand("run",d,Map.of(ds.getSysReportDatasetId(),records),Map.of()).sheets().get(0);}
 static Object at(Sheet s,int r,int c){return s.getCells().stream().filter(v->v.getRow()==r&&v.getColumn()==c).findFirst().orElseThrow().getValue();}
 @Test void staticAndMultiSheetRoundTrip() throws Exception {var d=template();var c=cell(d.getSheets().get(0),0,0,"中文长文本");c.getStyle().setBold(true);var m=new Merge();m.setStartRow(0);m.setEndRow(0);m.setStartColumn(0);m.setEndColumn(2);d.getSheets().get(0).getMerges().add(m);var second=json.convertValue(d.getSheets().get(0),Sheet.class);second.setSysReportSheetId(id());second.setSheetName("第二页");second.getCells().get(0).setId(id());d.getSheets().add(second);var loaded=json.readValue(json.writeValueAsString(d),ReportDefinition.class);assertThat(loaded).usingRecursiveComparison().isEqualTo(d);var result=engine.expand("run",loaded,Map.of(),Map.of());assertThat(result.sheets()).hasSize(2);assertThat(result.sheets().get(0).getMerges()).hasSize(1);assertThat(at(result.sheets().get(0),0,0)).isEqualTo("中文长文本");}
 @Test void detailAndMoneyAreExactAndEmptyDataRemovesDetailRows(){var d=template();var s=d.getSheets().get(0);var ds=dataset(d,"items","name","amount");ds.getFields().get(1).setDataType("DECIMAL");cell(s,0,0,"单据");bind(s,1,0,ds,0);var amount=bind(s,1,1,ds,1);amount.getStyle().setFormat("0.00");var total=cell(s,2,1,"");total.setExpression("SUM(data.items.amount)");region(s,ds,1,1,"DETAIL");var result=run(d,ds,List.of(Map.of("name","甲","amount",new BigDecimal("0.1")),Map.of("name","乙","amount",new BigDecimal("0.2"))));assertThat(at(result,1,0)).isEqualTo("甲");assertThat(at(result,2,1)).isEqualTo("0.20");assertThat(at(result,3,1)).isEqualTo("0.3");assertThat(result.getRowCount()).isEqualTo(6);var empty=run(d,ds,List.of());assertThat(at(empty,1,1)).isEqualTo("0");assertThat(empty.getRowCount()).isEqualTo(4);}
 @Test void horizontalExpansionShiftsAnchors(){var d=template();var s=d.getSheets().get(0);var ds=dataset(d,"data","name");var r=region(s,ds,0,4,"DETAIL");r.setStartColumn(0);r.setEndColumn(0);r.setDirection("COLUMNS");bind(s,0,0,ds,0);cell(s,0,1,"尾部");var layer=new Layer();layer.setId(id());layer.setAnchorRow(0);layer.setAnchorColumn(1);layer.setText("图层");s.getLayers().add(layer);var result=run(d,ds,List.of(Map.of("name","甲"),Map.of("name","乙")));assertThat(at(result,0,1)).isEqualTo("乙");assertThat(at(result,0,2)).isEqualTo("尾部");assertThat(result.getLayers().get(0).getAnchorColumn()).isEqualTo(2);}
 @Test void groupedSubtotalsAreCalculatedInGroupContext(){var d=template();var s=d.getSheets().get(0);var ds=dataset(d,"sales","name","amount");var r=region(s,ds,0,2,"GROUP");r.setHeaderRows(1);r.setFooterRows(1);r.setGroupFieldIds(List.of(ds.getFields().get(0).getSysReportDatasetFieldId()));bind(s,0,0,ds,0);bind(s,1,1,ds,1);cell(s,2,1,"").setExpression("SUM(group.amount)");var result=run(d,ds,List.of(Map.of("name","A","amount",new BigDecimal("1.2")),Map.of("name","A","amount",new BigDecimal("2.3")),Map.of("name","B","amount",5)));assertThat(at(result,3,1)).isEqualTo("3.5");assertThat(at(result,6,1)).isEqualTo("5");}
 @Test void crossTabIncludesMissingCombinationsAndTotals(){var d=template();var s=d.getSheets().get(0);var ds=dataset(d,"sales","city","month","amount");var r=region(s,ds,0,1,"CROSSTAB");r.setRowFieldId(ds.getFields().get(0).getSysReportDatasetFieldId());r.setColumnFieldId(ds.getFields().get(1).getSysReportDatasetFieldId());r.setValueFieldId(ds.getFields().get(2).getSysReportDatasetFieldId());cell(s,2,0,"后续");var result=run(d,ds,List.of(Map.of("city","沪","month","一月","amount",2),Map.of("city","京","month","二月","amount",3)));assertThat(at(result,1,2)).isEqualTo("0");assertThat(at(result,3,3)).isEqualTo("5");assertThat(at(result,4,0)).isEqualTo("后续");assertThat(run(d,ds,List.of()).getCells()).isNotEmpty();}
 @Test void masterDetailUsesRelationInsteadOfRepeatingRemoteQueries(){var d=template();var s=d.getSheets().get(0);var masters=dataset(d,"orders","id");var details=dataset(d,"lines","orderId","name");var parent=region(s,masters,0,2,"DETAIL");var child=region(s,details,1,1,"DETAIL");child.setParentId(parent.getId());var relation=new Link();relation.setSysReportLinkId(id());relation.setLinkName("主子关联");relation.setLinkType("DATASET_RELATION");relation.setConfig(Map.of("sourceDatasetId",masters.getSysReportDatasetId(),"sourceFieldId",masters.getFields().get(0).getSysReportDatasetFieldId(),"targetDatasetId",details.getSysReportDatasetId(),"targetFieldId",details.getFields().get(0).getSysReportDatasetFieldId()));d.getLinks().add(relation);child.setRelationId(relation.getSysReportLinkId());bind(s,0,0,masters,0);bind(s,1,1,details,1);var result=engine.expand("run",d,Map.of(masters.getSysReportDatasetId(),List.of(Map.of("id",1),Map.of("id",2)),details.getSysReportDatasetId(),List.of(Map.of("orderId",1,"name","甲"),Map.of("orderId",1,"name","乙"))),Map.of()).sheets().get(0);assertThat(at(result,1,1)).isEqualTo("甲");assertThat(at(result,2,1)).isEqualTo("乙");assertThat(at(result,4,0)).isEqualTo("2");}
 @Test void conditionsAndQrLayerUseTrustedComputedValues(){var d=template();var s=d.getSheets().get(0);var c=cell(s,0,0,12);var condition=new Condition();condition.setExpression("value > 10");var style=new Style();style.setColor("#ff0000");condition.setStyle(style);c.getConditions().add(condition);var layer=new Layer();layer.setId(id());layer.setType("BARCODE");layer.setText("中文单据001");s.getLayers().add(layer);var result=engine.expand("run",d,Map.of(),Map.of()).sheets().get(0);assertThat(result.getCells().get(0).getStyle().getColor()).isEqualTo("#ff0000");assertThat(result.getLayers().get(0).getImage()).startsWith("data:image/png;base64,");}
 @Test void cyclesAndMissingFieldsFailWithLocation(){var d=template();var s=d.getSheets().get(0);var a=cell(s,0,0,"");var b=cell(s,1,0,"");a.setExpression("cells['"+b.getId()+"']");b.setExpression("cells['"+a.getId()+"']");assertThatThrownBy(()->engine.expand("run",d,Map.of(),Map.of())).isInstanceOf(BusinessException.class).hasMessageContaining("循环引用");assertThatThrownBy(()->expressions.evaluate("row.missing + 1",Map.of("row",Map.of()),"Sheet1/A1")).isInstanceOf(BusinessException.class).hasMessageContaining("Sheet1/A1");}
 @Test void sandboxRejectsCodeAndDivisionByZero(){assertThatThrownBy(()->expressions.validate("java.lang.System.exit(0)")).isInstanceOf(BusinessException.class);assertThatThrownBy(()->expressions.validate("for x in data { x; }" )).isInstanceOf(BusinessException.class);assertThatThrownBy(()->expressions.evaluate("1 / 0",Map.of(),"A1")).isInstanceOf(BusinessException.class);assertThat(expressions.evaluate("ROUND(0.1 + 0.2, 2)",Map.of(),"A1")).isEqualTo(new BigDecimal("0.30"));}
 @Test void missingReferencesAreErrorsEvenWithoutArithmetic(){for(String expression:List.of("row.missing","row['missing']","data.unknown.amount"))assertThatThrownBy(()->expressions.evaluate(expression,Map.of("row",Map.of(),"data",Map.of()),"Sheet1/A1")).isInstanceOf(BusinessException.class).hasMessageContaining("Sheet1/A1");}
 @Test void rejectsMergeAcrossRegionBoundaryAndMalformedEntries(){var d=template();var s=d.getSheets().get(0);var ds=dataset(d,"items","amount");region(s,ds,1,1,"DETAIL");var merge=new Merge();merge.setStartRow(0);merge.setEndRow(1);merge.setStartColumn(0);merge.setEndColumn(0);s.getMerges().add(merge);assertThatThrownBy(()->validator.validate(d)).isInstanceOf(BusinessException.class).hasMessageContaining("区域边界");s.getMerges().clear();s.getCells().add(null);assertThatThrownBy(()->validator.validate(d)).isInstanceOf(BusinessException.class).hasMessageContaining("不能为空");}

 @Test void validationIssuesPointToTheActualCellRegionAndPrintGroup() {
     var definition = template();
     var sheet = definition.getSheets().get(0);
     var dataset = dataset(definition, "items", "amount");
     var cell = bind(sheet, 2, 3, dataset, 0);
     cell.getBinding().setFieldId(id());
     var exception = com.joeableframework.admin.modules.designer.engine.ReportValidationException.class;
     assertThatThrownBy(() -> validator.validate(definition)).isInstanceOfSatisfying(exception, ex -> {
         assertThat(ex.issue().code()).isEqualTo("REPORT_CELL_BINDING_INVALID");
         assertThat(ex.issue().sheetId()).isEqualTo(sheet.getSysReportSheetId());
         assertThat(ex.issue().row()).isEqualTo(2);
         assertThat(ex.issue().column()).isEqualTo(3);
         assertThat(ex.issue().datasetId()).isEqualTo(dataset.getSysReportDatasetId());
     });
     sheet.getCells().clear();
     var region = region(sheet, dataset, 1, 1, "DETAIL");
     region.setDirection("INVALID");
     assertThatThrownBy(() -> validator.validate(definition)).isInstanceOfSatisfying(exception, ex ->
             assertThat(ex.issue().objectId()).isEqualTo(region.getId()));
     sheet.getRegions().clear();
     sheet.getPrint().setPageBreakBeforeRows(List.of(9));
     assertThatThrownBy(() -> validator.validate(definition)).isInstanceOfSatisfying(exception, ex ->
             assertThat(ex.issue().field()).isEqualTo("pagination"));
 }

 @Test void staticDecimalTextAndExpressionsStayExactWhileUnsafeJsonNumbersAreRejected() {
     var definition = template();
     var cell = cell(definition.getSheets().get(0), 0, 0, new BigDecimal("123456789012345.123456"));
     assertThatThrownBy(() -> validator.validate(definition)).hasMessageContaining("JSON 数值精度损失");
     cell.setValue("123456789012345.123456");
     assertThat(engine.expand("run", definition, Map.of(), Map.of()).sheets().get(0).getCells().get(0).getValue())
             .isEqualTo("123456789012345.123456");
     cell.setValue("");
     cell.setExpression("123456789012345.123456");
     assertThat(engine.expand("run", definition, Map.of(), Map.of()).sheets().get(0).getCells().get(0).getValue())
             .isEqualTo("123456789012345.123456");
 }

 @Test void crossTabNumberFormatKeepsHeadersCornerAndTotals() {
     var d = template(); var s = d.getSheets().get(0);
     var ds = dataset(d, "sales", "city", "month", "amount");
     var r = region(s, ds, 0, 1, "CROSSTAB");
     r.setRowFieldId(ds.getFields().get(0).getSysReportDatasetFieldId());
     r.setColumnFieldId(ds.getFields().get(1).getSysReportDatasetFieldId());
     r.setValueFieldId(ds.getFields().get(2).getSysReportDatasetFieldId());
     cell(s, 0, 0, "").getStyle().setFormat("0.00");
     var result = run(d, ds, List.of(Map.of("city", "沪", "month", "一月", "amount", 2),
             Map.of("city", "京", "month", "二月", "amount", 3)));
     assertThat(at(result, 0, 0)).isEqualTo("");
     assertThat(at(result, 0, 1)).isEqualTo("一月");
     assertThat(at(result, 1, 0)).isEqualTo("沪");
     assertThat(at(result, 0, 3)).isEqualTo("合计");
     assertThat(at(result, 3, 0)).isEqualTo("合计");
     assertThat(at(result, 1, 1)).isEqualTo("2.00");
     assertThat(at(result, 1, 2)).isEqualTo("0.00");
     assertThat(at(result, 3, 3)).isEqualTo("5.00");
 }

 @Test void conditionsResolveForwardAndMultilevelValuesRegardlessOfCellOrder() {
     var d = template(); var s = d.getSheets().get(0);
     var a = cell(s, 0, 0, 1); var b = cell(s, 0, 1, ""); var c = cell(s, 0, 2, 10);
     b.setExpression("cells['" + c.getId() + "'] + 2");
     var condition = new Condition();
     condition.setExpression("cells['" + b.getId() + "'] == 12 && cells['" + a.getId() + "'] == 1");
     condition.getStyle().setColor("#ff0000"); a.getConditions().add(condition);
     var back = new Condition(); back.setExpression("cells['" + a.getId() + "'] == 1");
     back.getStyle().setColor("#0000ff"); b.getConditions().add(back);
     for (int order = 0; order < 2; order++) {
         var result = engine.expand("run", d, Map.of(), Map.of()).sheets().get(0);
         assertThat(result.getCells().stream().filter(cell -> cell.getColumn() == 0).findFirst().orElseThrow().getStyle().getColor()).isEqualTo("#ff0000");
         assertThat(result.getCells().stream().filter(cell -> cell.getColumn() == 1).findFirst().orElseThrow().getStyle().getColor()).isEqualTo("#0000ff");
         Collections.reverse(s.getCells());
     }
 }

 @Test void conditionDependenciesUseRawValuesFromEachDetailRow() {
     var d = template(); var s = d.getSheets().get(0); var ds = dataset(d, "items", "amount");
     ds.getFields().get(0).setDataType("DECIMAL");
     var label = cell(s, 0, 0, "金额"); var amount = bind(s, 0, 1, ds, 0);
     amount.getStyle().setFormat("0.00"); region(s, ds, 0, 0, "DETAIL");
     var condition = new Condition(); condition.setExpression("cells['" + amount.getId() + "'] > 5");
     condition.getStyle().setColor("#ff0000"); label.getConditions().add(condition);
     var result = run(d, ds, List.of(Map.of("amount", 10), Map.of("amount", 2)));
     assertThat(result.getCells().stream().filter(cell -> cell.getColumn() == 0).map(cell -> cell.getStyle().getColor()))
             .containsExactly("#ff0000", label.getStyle().getColor());
     assertThat(at(result, 0, 1)).isEqualTo("10.00");
     assertThat(at(result, 1, 1)).isEqualTo("2.00");
 }

 @Test void conditionDependenciesUseEachGroupContext() {
     var d = template(); var s = d.getSheets().get(0); var ds = dataset(d, "sales", "name", "amount");
     var r = region(s, ds, 0, 2, "GROUP"); r.setHeaderRows(1); r.setFooterRows(1);
     r.setGroupFieldIds(List.of(ds.getFields().get(0).getSysReportDatasetFieldId()));
     var label = cell(s, 2, 0, "合计"); var total = cell(s, 2, 1, ""); total.setExpression("SUM(group.amount)");
     var condition = new Condition(); condition.setExpression("cells['" + total.getId() + "'] > 5");
     condition.getStyle().setColor("#ff0000"); label.getConditions().add(condition);
     var result = run(d, ds, List.of(Map.of("name", "A", "amount", 10), Map.of("name", "A", "amount", 2), Map.of("name", "B", "amount", 1)));
     assertThat(result.getCells().stream().filter(cell -> cell.getColumn() == 0).map(cell -> cell.getStyle().getColor()))
             .containsExactly("#ff0000", label.getStyle().getColor());
 }

 @Test void conditionDependenciesStillRejectMissingCellsAndValueCycles() {
     var d = template(); var s = d.getSheets().get(0); var a = cell(s, 0, 0, "");
     var condition = new Condition(); condition.setExpression("cells['" + id() + "'] > 0"); a.getConditions().add(condition);
     assertThatThrownBy(() -> engine.expand("run", d, Map.of(), Map.of()))
             .isInstanceOf(BusinessException.class).hasMessageContaining("不存在的单元格");
     var b = cell(s, 0, 1, ""); var c = cell(s, 0, 2, "");
     condition.setExpression("cells['" + b.getId() + "'] > 0");
     b.setExpression("cells['" + c.getId() + "']"); c.setExpression("cells['" + b.getId() + "']");
     assertThatThrownBy(() -> engine.expand("run", d, Map.of(), Map.of()))
             .isInstanceOf(BusinessException.class).hasMessageContaining("循环引用");
 }
}
