package com.joeableframework.admin.modules.designer;
import com.joeableframework.admin.modules.designer.application.ReportJson;
import com.joeableframework.admin.modules.designer.engine.*;
import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.math.BigDecimal;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
class ReportCapacityTest {
 @Test void measuresFixedFiveThousandRowDetailAndTenThousandRowCrossTab() throws Exception {
 var expressions=new ReportExpressions();var engine=new ReportEngine(expressions,new ReportDefinitionValidator(expressions));
 var d=ReportEngineTest.template();var s=d.getSheets().get(0);var ds=ReportEngineTest.dataset(d,"items","amount","city","month");
 ReportEngineTest.bind(s,0,0,ds,0);ReportEngineTest.cell(s,0,1,"").setExpression("ROUND(row.amount * 1.1, 2)");ReportEngineTest.region(s,ds,0,0,"DETAIL");
 List<Map<String,Object>> rows=new ArrayList<>();for(int i=0;i<5000;i++)rows.add(Map.of("amount",new BigDecimal("0.30"),"city","C"+(i%100),"month","M"+(i/100%100)));
 long start=System.nanoTime();var detail=engine.expand("capacity",d,Map.of(ds.getSysReportDatasetId(),rows),Map.of());long detailMs=(System.nanoTime()-start)/1000000;assertThat(detail.sheets().get(0).getCells()).hasSize(10000);assertThat(ReportEngineTest.at(detail.sheets().get(0),4999,1)).isEqualTo("0.33");
 s.getRegions().clear();var cross=ReportEngineTest.region(s,ds,0,1,"CROSSTAB");cross.setRowFieldId(ds.getFields().get(1).getSysReportDatasetFieldId());cross.setColumnFieldId(ds.getFields().get(2).getSysReportDatasetFieldId());cross.setValueFieldId(ds.getFields().get(0).getSysReportDatasetFieldId());rows.clear();for(int i=0;i<10000;i++)rows.add(Map.of("amount",new BigDecimal("0.30"),"city","C"+(i%100),"month","M"+(i/100)));
 start=System.nanoTime();var result=engine.expand("cross",d,Map.of(ds.getSysReportDatasetId(),rows),Map.of());long crossMs=(System.nanoTime()-start)/1000000;assertThat(ReportEngineTest.at(result.sheets().get(0),101,101)).isEqualTo("3000");
 var output=Path.of("target/designer-verification");Files.createDirectories(output);Files.writeString(output.resolve("capacity.json"),ReportJson.createMapper().writeValueAsString(Map.of("detailRows",5000,"detailCells",10000,"detailMs",detailMs,"crossRows",10000,"crossCells",10404,"crossMs",crossMs,"scope","固定引擎样例，不包含远程取数、浏览器和打印")));
 }
}
