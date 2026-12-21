package com.joeableframework.admin.modules.designer;

import com.joeableframework.admin.modules.designer.engine.ReportException;
import com.joeableframework.admin.modules.designer.domain.dto.ReportDraftPreviewParam;
import tools.jackson.databind.ObjectMapper;
import com.joeableframework.admin.modules.designer.application.*;
import com.joeableframework.admin.modules.designer.application.ReportFonts;
import com.joeableframework.admin.modules.designer.application.ReportPrintPackages;
import com.joeableframework.admin.modules.designer.application.ReportTemplateCatalog;
import com.joeableframework.admin.modules.designer.application.ReportTemplatePackages;
import com.joeableframework.admin.modules.designer.convert.*;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportCommands;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportTemplateCommands.Import;
import com.joeableframework.admin.modules.designer.domain.entity.*;
import com.joeableframework.admin.modules.designer.data.ReportBuiltinTemplate;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.*;
import com.joeableframework.admin.modules.designer.dto.record.Provider;
import com.joeableframework.admin.modules.designer.dto.record.Snapshot;
import com.joeableframework.admin.modules.designer.engine.*;
import com.joeableframework.admin.modules.designer.export.ReportPdfExporter;
import com.joeableframework.admin.modules.designer.facade.impl.*;
import com.joeableframework.admin.modules.designer.service.*;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.admin.modules.designer.data.ReportAccess;
import org.junit.jupiter.api.*;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class ReportPersistenceTest {
 @Test void threeSourcesSaveAndReloadUsingOnlyFieldCode() {
   for (String source : List.of("test.provider", ReportJsonDataset.CODE, "designer.api")) {
     var definition = ReportEngineTest.template(); definition.setSysReportId(null);
     var dataset = ReportEngineTest.dataset(definition, "data", "sysUserName"); dataset.setProviderCode(source);
     if (ReportJsonDataset.CODE.equals(source)) dataset.setConfig(Map.of("jsonText", "[{\"sysUserName\":\"张三\"}]"));
     if ("designer.api".equals(source)) dataset.setConfig(Map.of("url", "https://external.example/orders", "method", "POST", "parameterMode", "JSON", "resultPath", "data"));
     var saved = facade.doSave(definition); stored(saved);
     var loaded = facade.doGetById(saved.getSysReportId());
     assertThat(loaded.getDatasets().get(0).getFields()).usingRecursiveComparison().isEqualTo(dataset.getFields());
     var row = fieldConvert.toEntity(loaded.getDatasets().get(0).getFields().get(0));
     assertThat(row.getFieldCode()).isEqualTo("sysUserName");
   }
 }
 final ISysReportService reports=mock(ISysReportService.class);final ISysReportSheetService sheets=mock(ISysReportSheetService.class);final ISysReportDatasetService datasets=mock(ISysReportDatasetService.class);final ISysReportDatasetFieldService fields=mock(ISysReportDatasetFieldService.class);final ISysReportDatasetParamService params=mock(ISysReportDatasetParamService.class);final ISysReportLinkService links=mock(ISysReportLinkService.class);
 final SysReportConvert reportConvert=Mappers.getMapper(SysReportConvert.class);final SysReportDatasetConvert datasetConvert=Mappers.getMapper(SysReportDatasetConvert.class);final SysReportDatasetFieldConvert fieldConvert=Mappers.getMapper(SysReportDatasetFieldConvert.class);final SysReportDatasetParamConvert paramConvert=Mappers.getMapper(SysReportDatasetParamConvert.class);final SysReportLinkConvert linkConvert=Mappers.getMapper(SysReportLinkConvert.class);
 final ObjectMapper json=tools.jackson.databind.json.JsonMapper.builder().build();final ReportExpressions expressions=new ReportExpressions();final ReportDefinitionValidator validator=new ReportDefinitionValidator(expressions);final ReportFiles files=mock(ReportFiles.class);final ReportAccess access=mock(ReportAccess.class);final PlatformTransactionManager transactions=mock(PlatformTransactionManager.class);final TransactionStatus status=mock(TransactionStatus.class);final ReportRunner runner=mock(ReportRunner.class);SysReportFacade facade;
 SysReportTemplateFacade templates;
 SysReportRuntimeFacade runtime;
 SysReportOutputFacade output;
 @BeforeEach void setup() throws Exception {facade=new SysReportFacade(reports,sheets,datasets,fields,params,links,reportConvert,datasetConvert,fieldConvert,paramConvert,linkConvert,validator,files,access,transactions,runner);
 templates=new SysReportTemplateFacade(facade,reports,links,validator,runner,files,mock(ReportTemplatePackages.class),mock(ReportTemplateCatalog.class),access,transactions);
 runtime=new SysReportRuntimeFacade(facade,reports,validator,expressions,runner,files,access);
 output=new SysReportOutputFacade(facade,runner,files,new ReportFonts(""),mock(ReportPdfExporter.class),mock(ReportPrintPackages.class));
 when(access.hasPermission(anyString())).thenReturn(true);when(transactions.getTransaction(any())).thenReturn(status);when(reports.save(any())).thenReturn(true);when(reports.updateAggregate(any(),anyLong())).thenReturn(true);}
 void stored(ReportDefinition d){var entity=reportConvert.toEntity(d);when(reports.getOptById(d.getSysReportId())).thenReturn(java.util.Optional.of(entity));when(sheets.listByOwners(anyCollection())).thenAnswer(invocation->{Collection<?> ids=invocation.getArgument(0);return ids.contains(d.getSysReportId())?d.getSheets().stream().map(s->{try{return new SysReportSheet().setSysReportSheetId(s.getSysReportSheetId()).setSysReportId(d.getSysReportId()).setSheetName(s.getSheetName()).setDesignJson(json.writeValueAsString(s));}catch(Exception ex){throw new IllegalStateException(ex);}}).toList():List.of();});when(datasets.listByOwners(anyCollection())).thenAnswer(invocation->{Collection<?> ids=invocation.getArgument(0);return ids.contains(d.getSysReportId())?d.getDatasets().stream().map(ds->datasetConvert.toEntity(ds).setSysReportId(d.getSysReportId()).setConfigJson(json.valueToTree(ds.getConfig()).toString())).toList():List.of();});when(fields.listByOwners(anyCollection())).thenReturn(d.getDatasets().stream().flatMap(ds->ds.getFields().stream().map(f->fieldConvert.toEntity(f).setSysReportDatasetId(ds.getSysReportDatasetId()).setFormatJson("{}"))).toList());when(links.listByOwners(anyCollection())).thenReturn(d.getLinks().stream().map(l->{try{return linkConvert.toEntity(l).setSysReportId(d.getSysReportId()).setConfigJson(json.writeValueAsString(l.getConfig()));}catch(Exception ex){throw new IllegalStateException(ex);}}).toList());}
 @Test void onlyChangedBusinessSourcesNeedMetadataAndFailureDoesNotEnterTransaction() {
     var d = ReportEngineTest.template();
     var ds = ReportEngineTest.dataset(d, "items", "amount");
     ds.setProviderCode("orders");
     ds.setConfig(Map.of("resultPath","orders"));
     stored(d);
     d.getSheets().get(0).setSheetName("新排版");
     facade.doSave(d);
     verify(runner, never()).validateDataset(any());
     clearInvocations(transactions);
     stored(json.convertValue(d, ReportDefinition.class));
     ds.setConfig(Map.of("resultPath","another"));
     doThrow(new ReportException("来源不可用")).when(runner).validateDataset(ds);
     assertThatThrownBy(() -> facade.doSave(d)).hasMessageContaining("来源不可用");
     verifyNoInteractions(transactions);
 }
 @Test void staleVersionRollsBackBeforeAnyChildMutation(){var d=ReportEngineTest.template();d.setVersion(5);stored(d);when(reports.updateAggregate(any(),eq(5L))).thenReturn(false);assertThatThrownBy(()->facade.doSave(d)).isInstanceOf(BusinessException.class).hasMessageContaining("其他用户修改");verify(transactions).rollback(status);verify(sheets,never()).saveSnapshot(anyCollection(),anyList());verify(transactions,never()).commit(any());}
 @Test void childFailureRollsBackRootMutation(){var d=ReportEngineTest.template();stored(d);ReportEngineTest.dataset(d,"items","amount");doThrow(new IllegalStateException("fixture")).when(fields).saveSnapshot(anyCollection(),anyList());assertThatThrownBy(()->facade.doSave(d)).isInstanceOf(IllegalStateException.class);verify(reports).updateAggregate(any(),eq(0L));verify(transactions).rollback(status);verify(transactions,never()).commit(any());}
 @Test void duplicateCodeRollsBack() {
    var duplicate=ReportEngineTest.template(); duplicate.setSysReportId(null);
    when(reports.existsCode(anyString(),isNull())).thenReturn(true);
    assertThatThrownBy(()->facade.doSave(duplicate)).isInstanceOf(BusinessException.class).hasMessageContaining("编码已存在");
    verify(transactions).rollback(status);
 }
 @Test void saveAsUsesUnsavedContentAndRemapsIdsWithoutUpdatingSource() throws Exception {
     var saved = ReportEngineTest.template();
     saved.setVersion(4);
     var cell = ReportEngineTest.cell(saved.getSheets().get(0),0,0,"服务器");
     stored(saved);
     var draft=json.convertValue(saved,ReportDefinition.class);
     draft.setVersion(3);
     draft.setReportCode("copy");
     draft.getSheets().get(0).getCells().get(0).setValue("本地");
     assertThatThrownBy(()->facade.doSave(draft)).isInstanceOf(ReportValidationException.class);
     when(access.hasPermission("Admin:Designer:SysReport:Create")).thenReturn(false);
     assertThatThrownBy(()->templates.doSaveAs(draft)).hasMessageContaining("无权");
     when(access.hasPermission("Admin:Designer:SysReport:Create")).thenReturn(true);
     var copy=templates.doSaveAs(draft);
     assertThat(copy.isDisabled()).isTrue();
     assertThat(copy.getVersion()).isZero();
     assertThat(copy.getSysReportId()).isNotEqualTo(saved.getSysReportId());
     var first=copy.getSheets().get(0).getCells().get(0);
     assertThat(first.getValue()).isEqualTo("本地");
     assertThat(first.getId()).isNotEqualTo(cell.getId());
     verify(reports,never()).updateAggregate(any(),anyLong());
     verify(reports).save(any());
 }
 @Test void copiesInternalIdentitiesButKeepsLiteralValuesAndExternalTargets(){var d=ReportEngineTest.template();var ds=ReportEngineTest.dataset(d,"items","amount");var s=d.getSheets().get(0);var a=ReportEngineTest.cell(s,0,0,ds.getFields().get(0).getSysReportDatasetFieldId());var b=ReportEngineTest.cell(s,1,0,"");b.setExpression("cells['"+a.getId()+"']");var group=ReportEngineTest.region(s,ds,2,3,"GROUP");group.setGroupFieldIds(List.of(ds.getFields().get(0).getSysReportDatasetFieldId()));var link=new Link();link.setSysReportLinkId(ReportEngineTest.id());link.setSysReportSheetId(s.getSysReportSheetId());link.setSourceKey(a.getId());link.setLinkType("REPORT_DRILL");link.setLinkName("外部钻取");link.setConfig(Map.of("targetReportId",ds.getSysReportDatasetId()));d.getLinks().add(link);stored(d);var result=templates.doCopy(new ReportCommands.Copy(d.getSysReportId(),0,"copy","报表副本"));var copied=result.getSheets().get(0);assertThat(copied.getSysReportSheetId()).isNotEqualTo(s.getSysReportSheetId());assertThat(copied.getCells().get(0).getValue()).isEqualTo(a.getValue());assertThat(copied.getCells().get(1).getExpression()).contains(copied.getCells().get(0).getId()).doesNotContain(a.getId());assertThat(copied.getRegions().get(0).getGroupFieldIds()).containsExactly(result.getDatasets().get(0).getFields().get(0).getSysReportDatasetFieldId());assertThat(result.getLinks().get(0).getConfig().get("targetReportId")).isEqualTo(ds.getSysReportDatasetId());}
 @Test void staticJsonSurvivesSaveReloadAndCopyWithNewBindingIdentities() {
   var d=ReportEngineTest.template();d.setSysReportId(null);var ds=ReportEngineTest.dataset(d,"jsonData","amount");
   ds.setProviderCode(ReportJsonDataset.CODE);ds.getFields().get(0).setDataType("DECIMAL");
   ds.setConfig(Map.of("jsonText","[{\"amount\":12345678901234567890.123456789}]"));
   ReportEngineTest.bind(d.getSheets().get(0),0,0,ds,0);
   var saved=facade.doSave(d);stored(saved);var loaded=facade.doGetById(saved.getSysReportId());
   assertThat(loaded.getDatasets().get(0).getConfig()).isEqualTo(ds.getConfig());
   var copied=templates.doCopy(new ReportCommands.Copy(saved.getSysReportId(),saved.getVersion(),"jsonCopy","JSON副本"));
   assertThat(copied.getDatasets().get(0).getConfig()).isEqualTo(ds.getConfig());
   assertThat(copied.getDatasets().get(0).getSysReportDatasetId()).isNotEqualTo(ds.getSysReportDatasetId());
   assertThat(copied.getSheets().get(0).getCells().get(0).getBinding().getFieldId()).isEqualTo(copied.getDatasets().get(0).getFields().get(0).getSysReportDatasetFieldId());
 }
 @Test void scalarDefaultValuesKeepJsonTypes() throws Exception {var d=ReportEngineTest.template();d.setSysReportId(null);var ds=ReportEngineTest.dataset(d,"items","amount");for(Object value:List.of(true,new BigDecimal("1.25"),"中文")){var p=new Param();p.setSysReportDatasetParamId(ReportEngineTest.id());p.setParamCode("p"+ds.getParams().size());p.setParamName("参数");p.setDataType(value instanceof Boolean?"BOOLEAN":value instanceof BigDecimal?"DECIMAL":"STRING");p.setDefaultValue(value);ds.getParams().add(p);}facade.doSave(d);var captor=ArgumentCaptor.forClass(List.class);verify(params).saveSnapshot(anyCollection(),captor.capture());List<?> records=captor.getValue();assertThat(json.readValue(((SysReportDatasetParam)records.get(0)).getDefaultValue(),Object.class)).isEqualTo(true);assertThat(json.readTree(((SysReportDatasetParam)records.get(1)).getDefaultValue()).textValue()).isEqualTo("1.25");assertThat(json.readValue(((SysReportDatasetParam)records.get(2)).getDefaultValue(),Object.class)).isEqualTo("中文");}

 @Test void nullCellCanOpenItsConfiguredLinkWithoutInventingAValue() {
     var definition = ReportEngineTest.template();
     var sheet = definition.getSheets().get(0);
     var cell = ReportEngineTest.cell(sheet, 0, 0, null);
     var link = new Link();
     link.setSysReportLinkId(ReportEngineTest.id());
     link.setSysReportSheetId(sheet.getSysReportSheetId());
     link.setSourceKey(cell.getId());
     link.setLinkType("URL");
     link.setConfig(Map.of("url", "https://example.com"));
     link.setLinkName("空值链接");
     definition.getLinks().add(link);
     stored(definition);
     var report = new ReportEngine(expressions, validator).expand(ReportEngineTest.id(), definition, Map.of(), Map.of());
     report.sheets().get(0).getCells().get(0).setValue(null);
     when(runner.snapshot(report.runId())).thenReturn(new Snapshot(1, "user", null, null, definition, report, Map.of()));
     var target = runtime.doInteraction(new ReportCommands.Interaction(report.runId(), link.getSysReportLinkId(), report.sheets().get(0).getCells().get(0).getId()));
     assertThat(target.url()).isEqualTo("https://example.com");
 }
 @Test void packageImportRebuildsInternalReferencesButKeepsLiteralDataAndSelfDrill() {
   var d=ReportEngineTest.template();var ds=ReportEngineTest.dataset(d,"items","amount");when(runner.providers()).thenReturn(List.of(new Provider("test.provider","测试来源",List.of(),List.of())));
   var sheet=d.getSheets().get(0);var first=ReportEngineTest.bind(sheet,0,0,ds,0);var literal=ReportEngineTest.cell(sheet,1,0,first.getId());
   var expression=ReportEngineTest.cell(sheet,2,0,"");expression.setExpression("cells['"+first.getId()+"']");literal.setHiddenExpression("cells['"+first.getId()+"'] == nil");
   var param=new Param();param.setSysReportDatasetParamId(ReportEngineTest.id());param.setParamCode("source");param.setParamName("原始值");param.setDefaultValue(first.getId());ds.getParams().add(param);
   var drill=new Link();drill.setSysReportLinkId(ReportEngineTest.id());drill.setSysReportSheetId(sheet.getSysReportSheetId());drill.setSourceKey(first.getId());drill.setLinkType("REPORT_DRILL");drill.setLinkName("自身钻取");drill.setConfig(new HashMap<>(Map.of("targetReportId",d.getSysReportId(),"targetSheetId",sheet.getSysReportSheetId())));d.getLinks().add(drill);
   when(files.ids(any())).thenCallRealMethod();var packages=new ReportTemplatePackages(files,new ReportFonts(""),validator);
   ReflectionTestUtils.setField(templates,"templatePackages",packages);
   var file=new MockMultipartFile("file","template.zip","application/zip",packages.export(d,Map.of()));
   var imported=templates.doImportPackage(file,"imported","导入模板");var cells=imported.getSheets().get(0).getCells();
   assertThat(imported.isDisabled()).isTrue();assertThat(imported.getSysReportId()).isNotEqualTo(d.getSysReportId());assertThat(cells.get(0).getId()).isNotEqualTo(first.getId());
   assertThat(cells.get(1).getValue()).isEqualTo(first.getId());assertThat(imported.getDatasets().get(0).getParams().get(0).getDefaultValue()).isEqualTo(first.getId());
   assertThat(cells.get(1).getHiddenExpression()).contains(cells.get(0).getId()).doesNotContain(first.getId());assertThat(cells.get(2).getExpression()).contains(cells.get(0).getId());
   assertThat(imported.getLinks().get(0).getConfig()).containsEntry("targetReportId",imported.getSysReportId()).containsEntry("targetSheetId",imported.getSheets().get(0).getSysReportSheetId());
   verify(files,never()).upload(any());
 }
 ReportTemplateCatalog standard(ReportDefinition source) {
   when(files.ids(any())).thenCallRealMethod();
   var packages=new ReportTemplatePackages(files,new ReportFonts(""),validator);
   ReflectionTestUtils.setField(templates,"templatePackages",packages);
   var catalog=(ReportTemplateCatalog)ReflectionTestUtils.getField(templates,"templateCatalog");
   var entry=mock(ReportBuiltinTemplate.class);
   when(entry.getReportCode()).thenReturn(source.getReportCode());
   when(entry.getReportName()).thenReturn("源码模板名称");
   when(catalog.entry(source.getReportCode())).thenReturn(entry);
   when(catalog.read(entry)).thenAnswer(call->packages.read(packages.export(source,Map.of())));
   return catalog;
 }
 Import standardCommand(ReportDefinition old,boolean update) {
   return new Import(old.getReportCode(),update,
       update?old.getSysReportId():null,update?old.getVersion():null);
 }
 @Test void standardImportCreatesDisabledAndDoesNotTrustPackageIdentity() {
   var source=ReportEngineTest.template();standard(source);
   var imported=templates.doImportStandardTemplate(standardCommand(source,false));
   assertThat(imported.getReportName()).isEqualTo("源码模板名称");assertThat(imported.isDisabled()).isTrue();
   assertThat(imported.getSysReportId()).isNotEqualTo(source.getSysReportId());
   verify(reports).save(any());verify(reports,never()).updateAggregate(any(),anyLong());
 }
 @Test void standardUpdateKeepsIdentitySheetAndEnabledStateButReplacesContent() {
   for(boolean disabled:List.of(false,true)) {
     var old=ReportEngineTest.template();old.setDisabled(disabled);old.setVersion(6);stored(old);
     when(reports.findByCode(old.getReportCode())).thenReturn(List.of(reportConvert.toEntity(old)));
     var source=ReportEngineTest.template();source.setReportCode(old.getReportCode());source.getSheets().get(0).setSheetName(old.getSheets().get(0).getSheetName());
     ReportEngineTest.cell(source.getSheets().get(0),0,0,"新版内容");standard(source);
     var updated=templates.doImportStandardTemplate(standardCommand(old,true));
     assertThat(updated.getSysReportId()).isEqualTo(old.getSysReportId());assertThat(updated.getVersion()).isEqualTo(7);
     assertThat(updated.isDisabled()).isEqualTo(disabled);assertThat(updated.getThumbnailFileId()).isNull();
     assertThat(updated.getSheets().get(0).getSysReportSheetId()).isEqualTo(old.getSheets().get(0).getSysReportSheetId());
     assertThat(updated.getSheets().get(0).getCells().get(0).getValue()).isEqualTo("新版内容");
   }
   verify(reports,never()).save(any());
 }
 @Test void standardUpdateRequiresExplicitConsentCurrentTargetAndVersion() {
   var old=ReportEngineTest.template();old.setVersion(5);stored(old);standard(old);
   when(reports.findByCode(old.getReportCode())).thenReturn(List.of(reportConvert.toEntity(old)));
   assertThatThrownBy(()->templates.doImportStandardTemplate(standardCommand(old,false))).hasMessageContaining("勾选更新");
   var command=new Import(old.getReportCode(),true,old.getSysReportId(),4L);
   assertThatThrownBy(()->templates.doImportStandardTemplate(command)).hasMessageContaining("其他用户修改");
   when(reports.findByCode(old.getReportCode())).thenReturn(List.of());
   assertThatThrownBy(()->templates.doImportStandardTemplate(standardCommand(old,true))).hasMessageContaining("目标模板已变化");
   verify(reports,never()).updateAggregate(any(),anyLong());verify(files,never()).upload(any());
 }
 @Test void standardUpdateRequiresDesignPermissionAndNoMissingDependencies() {
   var old=ReportEngineTest.template();standard(old);when(access.hasPermission("Admin:Designer:SysReport:Design")).thenReturn(false);
   assertThatThrownBy(()->templates.doImportStandardTemplate(standardCommand(old,true))).hasMessageContaining("无权更新");
   when(access.hasPermission("Admin:Designer:SysReport:Design")).thenReturn(true);
   when(runner.remoteDependencies(any())).thenReturn(List.of("内部数据源未运行"));
   assertThatThrownBy(()->templates.doImportStandardTemplate(standardCommand(old,false))).hasMessageContaining("补齐模板依赖");
   verify(reports,never()).save(any());
 }
 @Test void standardUpdateCannotRemoveExternallyReferencedSheet() {
   var old=ReportEngineTest.template();stored(old);when(reports.findByCode(old.getReportCode())).thenReturn(List.of(reportConvert.toEntity(old)));
   var source=ReportEngineTest.template();source.setReportCode(old.getReportCode());source.getSheets().get(0).setSheetName("改名工作表");standard(source);
   var link=new SysReportLink().setSysReportId(ReportEngineTest.id()).setLinkName("外部钻取")
       .setConfigJson("{\"targetReportId\":\""+old.getSysReportId()+"\",\"targetSheetId\":\""+old.getSheets().get(0).getSysReportSheetId()+"\"}");
   when(links.listDrillLinks()).thenReturn(List.of(link));
   assertThatThrownBy(()->templates.doImportStandardTemplate(standardCommand(old,true))).hasMessageContaining("被其他报表引用");
   verify(reports,never()).updateAggregate(any(),anyLong());
 }
 @Test void standardUpdateChildFailureRollsBack() {
   var old=ReportEngineTest.template();stored(old);standard(old);when(reports.findByCode(old.getReportCode())).thenReturn(List.of(reportConvert.toEntity(old)));
   doThrow(new IllegalStateException("子记录写入失败")).when(fields).saveSnapshot(anyCollection(),anyList());
   assertThatThrownBy(()->templates.doImportStandardTemplate(standardCommand(old,true))).hasMessageContaining("子记录写入失败");
   verify(transactions).rollback(status);verify(transactions,never()).commit(any());
 }

 @Test void standardUpdatePreservesExistingCodeSpelling() {
   var old=ReportEngineTest.template();old.setReportCode("existing_code");stored(old);
   var source=ReportEngineTest.template();source.setReportCode("EXISTING_CODE");standard(source);
   when(reports.findByCode("EXISTING_CODE")).thenReturn(List.of(reportConvert.toEntity(old)));
   var result=templates.doImportStandardTemplate(new Import(
       "EXISTING_CODE",true,old.getSysReportId(),old.getVersion()));
   assertThat(result.getReportCode()).isEqualTo("existing_code");
 }

    @Test void previewChecksCreationAndImageScopeWithoutWriting() {
        var draft = ReportEngineTest.template();
        draft.setSysReportId(null);
        draft.setReportCode("");
        var request = new ReportDraftPreviewParam(draft, Map.of());
        when(access.hasPermission("Admin:Designer:SysReport:Create")).thenReturn(false);
        assertThatThrownBy(() -> runtime.doPreviewDraft(request)).hasMessageContaining("无权");
        when(access.hasPermission("Admin:Designer:SysReport:Create")).thenReturn(true);
        when(files.ids(draft)).thenReturn(java.util.Set.of(ReportEngineTest.id()));
        assertThatThrownBy(() -> runtime.doPreviewDraft(request)).hasMessageContaining("图片");
        verifyNoInteractions(runner, reports, transactions);
    }

    @Test void existingDisabledDraftChecksVersionAndUsesServerState() throws Exception {
        var saved = ReportEngineTest.template();
        saved.setDisabled(true);
        stored(saved);
        var draft = json.convertValue(saved, ReportDefinition.class);
        draft.setDisabled(false);
        var request = new ReportDraftPreviewParam(draft, Map.of());
        when(access.hasPermission("Admin:Designer:SysReport:Design")).thenReturn(false);
        assertThatThrownBy(() -> runtime.doPreviewDraft(request)).hasMessageContaining("无权");
        when(access.hasPermission("Admin:Designer:SysReport:Design")).thenReturn(true);
        draft.setVersion(saved.getVersion() + 1);
        assertThatThrownBy(() -> runtime.doPreviewDraft(request)).hasMessageContaining("版本");
        draft.setVersion(saved.getVersion());
        runtime.doPreviewDraft(request);
        assertThat(draft.isDisabled()).isTrue();
        verify(runner).previewDraft(any(), eq(Map.of()));
        verifyNoInteractions(transactions);
        verify(reports, never()).updateAggregate(any(), anyLong());
    }
}
