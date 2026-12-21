package com.joeableframework.admin.modules.designer.facade.impl;

import com.joeableframework.admin.modules.designer.engine.ReportException;

import cn.hutool.core.util.IdUtil;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import com.joeableframework.admin.modules.designer.application.ReportFiles;
import com.joeableframework.admin.modules.designer.application.ReportJson;
import com.joeableframework.admin.modules.designer.application.ReportRunner;
import com.joeableframework.admin.modules.designer.application.ReportTemplateCatalog;
import com.joeableframework.admin.modules.designer.application.ReportTemplatePackages;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportCommands;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportTemplateCommands;
import com.joeableframework.admin.modules.designer.dto.record.Contents;
import com.joeableframework.admin.modules.designer.dto.record.Inspection;
import com.joeableframework.admin.modules.designer.dto.record.Provider;
import com.joeableframework.admin.modules.designer.convert.*;
import com.joeableframework.admin.modules.designer.domain.dto.*;
import com.joeableframework.admin.modules.designer.domain.entity.*;
import com.joeableframework.admin.modules.designer.domain.model.*;
import com.joeableframework.admin.modules.designer.engine.*;
import com.joeableframework.admin.modules.designer.facade.ISysReportTemplateFacade;
import com.joeableframework.admin.modules.designer.service.*;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.admin.modules.designer.data.ReportAccess;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;
import java.util.stream.Collectors;
import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

@Slf4j
@Service
@RequiredArgsConstructor
public class SysReportTemplateFacade implements ISysReportTemplateFacade {
    private final SysReportFacade facade;
    private final ISysReportService reports;
    private final ISysReportLinkService links;
    private final ObjectMapper json = ReportJson.createMapper();
    private final ReportDefinitionValidator validator;
    private final ReportRunner runner;
    private final ReportFiles files;
    private final ReportTemplatePackages templatePackages;
    private final ReportTemplateCatalog templateCatalog;
    private final ReportAccess access;
    private final PlatformTransactionManager transactionManager;

    @Override public ReportDefinition doCopy(ReportCommands.Copy command) {
        ReportDefinition source = facade.doGetById(command.sysReportId());
        require(source.getVersion() == command.version(), "模板版本已变化，请重新加载");
        return copyDefinition(source, command.reportCode(), command.reportName(), source, false);
    }

    @Override public ReportDefinition doSaveAs(ReportDefinition input) {
        require(access.hasPermission("Admin:Designer:SysReport:Design") && access.hasPermission("Admin:Designer:SysReport:Create"), "无权另存报表");
        require(input != null && input.getSysReportId() != null, "另存需要原模板标识");
        validator.validate(input);
        var original = facade.doGetById(input.getSysReportId());
        // 原模板可能已更新。仅使用它核对归属，副本由当前编辑内容生成。
        return copyDefinition(input, input.getReportCode(), input.getReportName(), original, true);
    }

    private ReportDefinition copyDefinition(ReportDefinition source, String code, String name,
                                            ReportDefinition original, boolean saveAs) {
        JsonNode tree = json.valueToTree(source);
        Map<String,String> remapping = objectIds(source);
        remap(tree, remapping);
        ReportDefinition copy = json.convertValue(tree, ReportDefinition.class);
        copy.setSysReportId(null); copy.setVersion(0); copy.setReportCode(code); copy.setReportName(name);
        if (saveAs || !access.hasPermission("Admin:Designer:SysReport:Enabled")) copy.setDisabled(true);
        if (saveAs) {
            copy.setSysReportId(id());
            for (var link : copy.getLinks()) {
                if ("REPORT_DRILL".equals(link.getLinkType()) && link.getConfig() != null
                        && Objects.equals(source.getSysReportId(), link.getConfig().get("targetReportId"))) {
                    link.getConfig().put("targetReportId", copy.getSysReportId());
                }
            }
        }
        validator.validate(copy);
        return new TransactionTemplate(transactionManager).execute(status -> {
            files.validate(copy, files.ids(original));
            return facade.saveDefinition(copy, true);
        });
    }

    private Map<String,String> objectIds(ReportDefinition source) {
        Map<String, String> remapping = new HashMap<>();
        for (var sheet : source.getSheets()) {
            remapping.put(sheet.getSysReportSheetId(), id());
            sheet.getCells().forEach(cell -> remapping.put(cell.getId(), id()));
            sheet.getRegions().forEach(region -> remapping.put(region.getId(), id()));
            sheet.getLayers().forEach(layer -> remapping.put(layer.getId(), id()));
        }
        for (var dataset : source.getDatasets()) {
            remapping.put(dataset.getSysReportDatasetId(), id());
            dataset.getFields().forEach(field -> remapping.put(field.getSysReportDatasetFieldId(), id()));
            dataset.getParams().forEach(param -> remapping.put(param.getSysReportDatasetParamId(), id()));
        }
        source.getLinks().forEach(link -> remapping.put(link.getSysReportLinkId(), id()));
        return remapping;
    }
    @Override public byte[] doExportPackage(String reportId) {
        require(access.hasPermission("Admin:Designer:SysReport:Design")&&access.hasPermission("Admin:Designer:SysReport:ExportPdf"),"无权导出模板包");
        ReportDefinition definition=facade.doGetById(reportId);Map<String,String> targets=new HashMap<>(), targetSheets=new HashMap<>();
        for(var link:definition.getLinks())if("REPORT_DRILL".equals(link.getLinkType())){
            String target=Objects.toString(link.getConfig().get("targetReportId"),"");if(!target.equals(reportId)){
                targets.put(target,facade.requireReport(target).getReportCode());Object targetSheet=link.getConfig().get("targetSheetId");
                if(targetSheet!=null)targetSheets.put(targetSheet.toString(),facade.doGetById(target).getSheets().stream().filter(sheet->sheet.getSysReportSheetId().equals(targetSheet.toString())).findFirst().orElseThrow(()->new ReportException("钻取目标工作表不存在")).getSheetName());
            }
        }
        return templatePackages.export(definition,targets,targetSheets);
    }
    private Inspection inspectPackage(
            Contents contents) {
        require(access.hasPermission("Admin:Designer:SysReport:Create"),"无权导入模板包");
        require(contents.assets().isEmpty()||access.hasPermission("Admin:Designer:SysReport:Design"),"含图片的模板包还需要设计权限");
        Set<String> targets=new HashSet<>();for(String code:contents.drillTargets().values())if(reports.findByCode(code).size()==1)targets.add(code);
        var inspection=templatePackages.inspect(contents,runner.providers().stream().map(Provider::code).collect(Collectors.toSet()),targets);
        List<String> missing=new ArrayList<>(inspection.missingDependencies());
        missing.addAll(runner.remoteDependencies(contents.definition()));
        for(var link:contents.definition().getLinks())if("REPORT_DRILL".equals(link.getLinkType())){
            String code=contents.drillTargets().get(Objects.toString(link.getConfig().get("targetReportId")));Object sheetId=link.getConfig().get("targetSheetId");
            if(code!=null&&sheetId!=null&&targets.contains(code)){
                String name=contents.drillSheets().get(sheetId.toString());
                if(facade.doGetById(reports.findByCode(code).get(0).getSysReportId()).getSheets().stream().noneMatch(sheet->sheet.getSheetName().equals(name)))missing.add("钻取工作表："+code+"/"+name);
            }
        }
        return new Inspection(inspection.reportName(),inspection.reportCode(),inspection.sheetCount(),inspection.datasetCount(),inspection.imageCount(),missing.stream().distinct().toList());
    }
    @Override public Inspection doInspectPackage(MultipartFile file) {
        return inspectPackage(templatePackages.read(file));
    }
    @Override public ReportDefinition doImportPackage(MultipartFile file,String reportCode,String reportName) {
        var contents = templatePackages.read(file);
        requireDependencies(contents);
        return importTransaction().execute(status -> {
            require(!reports.existsCode(reportCode, null), "模板编码已存在");
            return persistImport(contents, prepareImport(contents, reportCode, reportName, null), true);
        });
    }

    @Override public List<ReportTemplateCommands.Choice> doStandardTemplates() {
        require(access.hasPermission("Admin:Designer:SysReport:Create"), "无权导入模板");
        return templateCatalog.choices();
    }

    @Override public ReportTemplateCommands.Inspection doInspectStandardTemplate(ReportTemplateCommands.Inspect command) {
        var entry = templateCatalog.entry(command.templateCode());
        var inspection = inspectPackage(templateCatalog.read(entry));
        var matches = reports.findByCode(entry.getReportCode());
        require(matches.size() <= 1, "模板编码重复，请联系管理员处理");
        var existing = matches.isEmpty() ? null : matches.get(0);
        return new ReportTemplateCommands.Inspection(entry.getReportCode(), entry.getReportName(), inspection.sheetCount(),
                inspection.datasetCount(), inspection.imageCount(), inspection.missingDependencies(), existing == null ? null :
                new ReportTemplateCommands.Existing(existing.getSysReportId(), existing.getReportName(), existing.getVersion(), existing.isDisabled()));
    }

    @Override public ReportDefinition doImportStandardTemplate(ReportTemplateCommands.Import command) {
        require(access.hasPermission("Admin:Designer:SysReport:Create"), "无权导入模板");
        if (command.updateExisting()) require(access.hasPermission("Admin:Designer:SysReport:Design"), "无权更新已有模板");
        var entry = templateCatalog.entry(command.templateCode());
        var contents = templateCatalog.read(entry);
        requireDependencies(contents);
        return importTransaction().execute(status -> {
            var matches = reports.findByCode(entry.getReportCode());
            require(matches.size() <= 1, "模板编码重复，请联系管理员处理");
            ReportDefinition previous = null;
            if (command.updateExisting()) {
                require(command.existingReportId() != null && command.version() != null && matches.size() == 1
                        && command.existingReportId().equals(matches.get(0).getSysReportId()), "目标模板已变化，请重新检查");
                previous = facade.doGetById(command.existingReportId());
                require(previous.getVersion() == command.version(), "模板已被其他用户修改，请重新检查后再更新");
            } else {
                require(matches.isEmpty(), "模板代码已存在，请重新检查并勾选更新已有模板");
                require(command.existingReportId() == null && command.version() == null, "新增模板不能指定已有模板");
            }
            var definition = prepareImport(contents, entry.getReportCode(), entry.getReportName(), previous);
            return persistImport(contents, definition, previous == null);
        });
    }

    private void requireDependencies(Contents contents) {
        var inspection = inspectPackage(contents);
        require(inspection.missingDependencies().isEmpty(), "请先补齐模板依赖：" + String.join("、", inspection.missingDependencies()));
    }

    private ReportDefinition prepareImport(Contents contents,
                                           String reportCode, String reportName, ReportDefinition previous) {
        var source = contents.definition();
        Map<String,String> mapping = objectIds(source);
        String reportId = previous == null ? id() : previous.getSysReportId();
        if (source.getSysReportId() != null) mapping.put(source.getSysReportId(), reportId);
        if (previous != null) {
            for (var sheet : source.getSheets()) previous.getSheets().stream()
                    .filter(old -> old.getSheetName().equalsIgnoreCase(sheet.getSheetName())).findFirst()
                    .ifPresent(old -> mapping.put(sheet.getSysReportSheetId(), old.getSysReportSheetId()));
        }
        for (var target : contents.drillTargets().entrySet()) {
            var matches = reports.findByCode(target.getValue());
            require(matches.size() == 1, "钻取目标模板已变化，请重新检查：" + target.getValue());
            mapping.put(target.getKey(), matches.get(0).getSysReportId());
        }
        for (var link : source.getLinks()) if ("REPORT_DRILL".equals(link.getLinkType())) {
            String code = contents.drillTargets().get(Objects.toString(link.getConfig().get("targetReportId")));
            Object sheetId = link.getConfig().get("targetSheetId");
            if (code != null && sheetId != null) {
                String name = contents.drillSheets().get(sheetId.toString());
                mapping.put(sheetId.toString(), facade.doGetById(mapping.get(Objects.toString(link.getConfig().get("targetReportId"))))
                        .getSheets().stream().filter(sheet -> sheet.getSheetName().equals(name)).findFirst()
                        .orElseThrow(() -> new ReportException("钻取目标工作表不存在")).getSysReportSheetId());
            }
        }
        JsonNode tree = json.valueToTree(source);
        remap(tree, mapping);
        var definition = json.convertValue(tree, ReportDefinition.class);
        definition.setSysReportId(reportId);
        definition.setReportCode(previous == null ? reportCode : previous.getReportCode());
        definition.setReportName(reportName);
        definition.setVersion(previous == null ? 0 : previous.getVersion());
        definition.setDisabled(previous == null || previous.isDisabled());
        definition.setThumbnailFileId(null);
        for (var link : definition.getLinks()) if ("REPORT_DRILL".equals(link.getLinkType())) {
            String target = Objects.toString(link.getConfig().get("targetReportId"));
            link.getConfig().put("targetReportId", mapping.getOrDefault(target, target));
        }
        validator.validate(definition);
        if (previous != null) validateRemovedSheets(previous, definition);
        return definition;
    }

    private void validateRemovedSheets(ReportDefinition previous, ReportDefinition next) {
        var kept = next.getSheets().stream().map(ReportDefinition.Sheet::getSysReportSheetId).collect(Collectors.toSet());
        var removed = previous.getSheets().stream().map(ReportDefinition.Sheet::getSysReportSheetId).filter(id -> !kept.contains(id))
                .collect(Collectors.toSet());
        if (removed.isEmpty()) return;
        for (var link : links.listDrillLinks()) if (!previous.getSysReportId().equals(link.getSysReportId())) {
            var config = facade.object(link.getConfigJson());
            require(!previous.getSysReportId().equals(config.get("targetReportId")) || !removed.contains(config.get("targetSheetId")),
                    "工作表被其他报表引用，不能删除或改名，请先处理关联：" + link.getLinkName());
        }
    }

    private TransactionTemplate importTransaction() {
        var transaction = new TransactionTemplate(transactionManager);
        transaction.setIsolationLevel(TransactionTemplate.ISOLATION_SERIALIZABLE);
        return transaction;
    }

    private ReportDefinition persistImport(Contents contents,
                                          ReportDefinition definition, boolean creating) {
        Map<String,String> images = templatePackages.upload(contents);
        for (var sheet : definition.getSheets()) {
            if (sheet.getPrint().getBackgroundFileId() != null) sheet.getPrint().setBackgroundFileId(images.get(sheet.getPrint().getBackgroundFileId()));
            sheet.getLayers().stream().filter(layer -> layer.getFileId() != null).forEach(layer -> layer.setFileId(images.get(layer.getFileId())));
        }
        files.validate(definition, Set.of());
        return facade.saveDefinition(definition, creating);
    }

    private static String id() { return IdUtil.simpleUUID(); }
    private static final java.util.regex.Pattern CELL_REFERENCE =
            java.util.regex.Pattern.compile("\\bcells\\s*\\[\\s*(['\"])([\\w-]+)\\1\\s*\\]");

    private static String remapCells(String expression, Map<String, String> mapping) {
        return CELL_REFERENCE.matcher(expression).replaceAll(match -> {
            String id = match.group(2);
            String replacement = mapping.get(id);
            return java.util.regex.Matcher.quoteReplacement(replacement == null ? match.group() : match.group().replace(id, replacement));
        });
    }

    private void remap(JsonNode node, Map<String, String> mapping) {
        if (node.isArray()) { node.forEach(child -> remap(child, mapping)); return; }
        if (!node.isObject()) return;
        ObjectNode object = (ObjectNode) node;
        List<String> names = List.copyOf(object.propertyNames());
        for (String name : names) {
            JsonNode child = object.get(name);
            if(Set.of("defaultValue","control","format","parameterMappings").contains(name)||"config".equals(name)&&!object.has("linkType"))continue;
            if ("groupFieldIds".equals(name) && child.isArray()) {
                for (int i = 0; i < child.size(); i++) {
                    String oldId = child.get(i).asString();
                    ((ArrayNode) child).set(i, json.getNodeFactory().textNode(mapping.getOrDefault(oldId, oldId)));
                }
            } else if (child.isString()) {
                String value = child.asString();
                if (mapping.containsKey(value) && (name.startsWith("sysReport") && name.endsWith("Id")
                        || Set.of("id", "datasetId", "fieldId", "parentId", "relationId", "rowFieldId", "columnFieldId",
                        "valueFieldId", "categoryFieldId", "regionId", "targetSheetId", "sourceKey", "sourceDatasetId", "targetDatasetId", "sourceFieldId", "targetFieldId").contains(name))) object.put(name, mapping.get(value));
                else if ("expression".equals(name) || "hiddenExpression".equals(name)) {
                    object.put(name, remapCells(value, mapping));
                }
            } else if("rowHiddenExpressions".equals(name)&&child.isObject()) {
                child.properties().forEach(entry -> ((ObjectNode) child).put(entry.getKey(),
                        remapCells(entry.getValue().asString(), mapping)));
            } else remap(child, mapping);
        }
    }
}
