package com.joeableframework.admin.modules.designer.facade.impl;

import com.joeableframework.admin.modules.designer.engine.ReportException;

import com.joeableframework.admin.modules.designer.domain.dto.ReportDraftPreviewParam;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportDraftPreviewResult;

import com.joeableframework.admin.modules.designer.application.ReportFiles;
import com.joeableframework.admin.modules.designer.application.ReportRunner;
import com.joeableframework.admin.modules.designer.application.ReportRuntimeParameters;
import com.joeableframework.admin.modules.designer.domain.dto.record.ExpandedReport;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportCommands;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportDatasetCommands;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportRuntime;
import com.joeableframework.admin.modules.designer.dto.record.Provider;
import com.joeableframework.admin.modules.designer.dto.record.Snapshot;
import com.joeableframework.admin.modules.designer.engine.ReportEngine;
import com.joeableframework.admin.modules.designer.engine.ReportValues;
import com.joeableframework.admin.modules.designer.convert.*;
import com.joeableframework.admin.modules.designer.domain.dto.*;
import com.joeableframework.admin.modules.designer.domain.entity.*;
import com.joeableframework.admin.modules.designer.domain.model.*;
import com.joeableframework.admin.modules.designer.engine.*;
import com.joeableframework.admin.modules.designer.facade.ISysReportRuntimeFacade;
import com.joeableframework.admin.modules.designer.service.*;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.admin.modules.designer.data.ReportAccess;
import com.joeableframework.admin.modules.designer.data.ReportDataProvider.Action;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;
import java.math.BigDecimal;
import java.util.*;
import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

@Service
@RequiredArgsConstructor
public class SysReportRuntimeFacade implements ISysReportRuntimeFacade {
    private final SysReportFacade facade;
    private final ISysReportService reports;
    private final ReportDefinitionValidator validator;
    private final ReportExpressions expressions;
    private final ReportRunner runner;
    private final ReportFiles files;
    private final ReportAccess access;

    @Override public List<Provider> doProviders() { return runner.providers(); }
    @Override public List<ReportDatasetCommands.AuthReference> doExternalAuthReferences() { return runner.externalAuthReferences(); }
    @Override public ReportDatasetCommands.Description doDatasetApiParse(ReportDatasetCommands.Preview command) {
        if (!access.hasPermission("Admin:Designer:SysReport:Preview")) throw new org.springframework.security.access.AccessDeniedException("无权预览数据集");
        return runner.parseApi(command.dataset(), command.parameters());
    }
    @Override public ReportDatasetCommands.Description doDatasetDescribe(ReportDatasetCommands.Describe command) {
        return runner.describe(command.dataset(), command.validate());
    }
    @Override public ReportDatasetCommands.Result doDatasetPreview(ReportDatasetCommands.Preview command) {
        if (!access.hasPermission("Admin:Designer:SysReport:Preview")) throw new org.springframework.security.access.AccessDeniedException("无权预览数据集");
        return runner.preview(command.dataset(), command.parameters());
    }
    @Override public ReportDraftPreviewResult doPreviewDraft(ReportDraftPreviewParam command) {
        require(command != null && command.definition() != null, "草稿内容不能为空");
        var definition = command.definition();
        boolean creating = definition.getSysReportId() == null;
        require(access.hasPermission("Admin:Designer:SysReport:Preview")
                && access.hasPermission(creating ? "Admin:Designer:SysReport:Create" : "Admin:Designer:SysReport:Design"), "无权预览此草稿");
        var validated = validator.validateForRun(definition, true);
        if (creating) {
            require(definition.getVersion() == 0, "新建草稿版本无效");
            require(files.ids(definition).isEmpty(), "新建模板请先保存再使用图片");
        } else {
            var previous = facade.doGetById(definition.getSysReportId());
            require(previous.getVersion() == definition.getVersion(), "模板版本已变化，请重新加载");
            definition.setDisabled(previous.isDisabled());
            validator.validateDatasetChanges(previous, definition);
            files.validate(definition, files.ids(previous));
        }
        return runner.previewDraft(validated, command.parameters());
    }

    @Override public ExpandedReport doRun(ReportRunParam command) {
        ReportDefinition definition = facade.doGetById(command.getSysReportId());
        require(definition.getVersion() == command.getVersion(), "模板版本已变化，请重新加载");
        return runner.run(definition, command.getParameters());
    }
    private ReportDefinition definitionByCode(String code) {
        require(code != null && !code.isBlank() && code.length() <= 50, "模板编码无效");
        var matches = reports.findByCode(code);
        require(!matches.isEmpty(), "报表模板不存在");
        require(matches.size() == 1, "模板编码重复，请联系管理员处理");
        var definition = facade.doGetById(matches.get(0).getSysReportId());
        require(!definition.isDisabled(), "模板已停用");
        require(definition.getVersion() == matches.get(0).getVersion(), "模板在读取期间发生变化，请重新加载");
        return definition;
    }
    @Override public ReportRuntime.Definition doRuntimeDefinition(String reportCode) {
        var definition = definitionByCode(reportCode);
        validator.validate(definition);
        runner.authorize(definition);
        return new ReportRuntime.Definition(definition.getReportCode(), definition.getReportName(), definition.getVersion(),
                ReportRuntimeParameters.definitions(definition));
    }
    @Override public ReportRuntime.Receipt doRunByCode(ReportRuntime.Run command) {
        var definition = definitionByCode(command.reportCode());
        // 数据库排序规则可能忽略大小写，业务授权只适用于实际登记的模板编码。
        require(command.reportCode().equals(definition.getReportCode()), "业务报表编码与登记模板不匹配");
        var report = runner.runByCode(definition, command.parameters());
        return new ReportRuntime.Receipt(report.runId(), runner.expiresIn(report.runId()));
    }
    @Override public ReportRuntime.Result doRunResult(String runId) {
        var snapshot = runner.snapshot(runId);
        runner.requireAction(snapshot, Action.PREVIEW);
        require(!facade.requireReport(snapshot.report().sysReportId()).isDisabled(), "模板已停用，不能读取运行结果");
        Map<String, Map<String, Object>> parameters = new LinkedHashMap<>();
        snapshot.parameters().forEach((dataset, values) -> {
            Map<String, Object> stored = new LinkedHashMap<>();
            values.forEach((key, value) -> stored.put(key, ReportValues.stored(value)));
            parameters.put(dataset, stored);
        });
        return new ReportRuntime.Result(snapshot.definition(), snapshot.report(), parameters,
                ReportRuntimeParameters.definitions(snapshot.definition()), runner.expiresIn(runId), snapshot.allowedActions());
    }
    @Override public void doValidateExpression(String expression) { expressions.validate(expression); }
    @Override public String doFormatPreview(ReportCommands.FormatPreview command) {
        Object value = command.sampleValue();
        if ("NUMBER".equals(command.sampleType())) {
            require(command.sampleValue().matches("[+-]?\\d+(?:\\.\\d+)?"), "示例数值须为有效的普通十进制数");
            value = new BigDecimal(command.sampleValue());
        }
        if (command.format() != null && !command.format().isBlank() && !command.format().startsWith("date:")) {
            try {
                var number = new BigDecimal(command.sampleValue());
                require(number.precision() <= 1000 && Math.abs((long) number.scale()) <= 1000, "示例数值精度或数量级过大");
            } catch (NumberFormatException ignored) {
                // 非数值文本沿用运行时原样输出规则。
            }
        }
        return ReportEngine.format(value, command.format());
    }
    @Override public ReportCommands.Target doInteraction(ReportCommands.Interaction command) {
        Snapshot snapshot = runner.snapshot(command.runId());
        require(snapshot.allowedActions() == null, "业务打印入口不支持报表跳转");
        require(!facade.requireReport(snapshot.report().sysReportId()).isDisabled(), "模板已停用");
        var link = snapshot.definition().getLinks().stream().filter(l -> l.getSysReportLinkId().equals(command.linkId()))
                .findFirst().orElseThrow(() -> new ReportException("报表交互配置不存在"));
        require(!"DATASET_RELATION".equals(link.getLinkType()), "数据集关联不能作为交互打开");
        var sheet = snapshot.report().sheets().stream().filter(s -> s.getSysReportSheetId().equals(link.getSysReportSheetId())).findFirst().orElseThrow();
        require(command.elementId() != null && command.elementId().startsWith(link.getSourceKey() + ":"), "交互来源无效");
        var selectedCell = sheet.getCells().stream().filter(c -> c.getId().equals(command.elementId())).findFirst();
        Object value = selectedCell.map(ReportDefinition.Cell::getRawValue).orElse(null);
        boolean exists = selectedCell.isPresent() || sheet.getLayers().stream().anyMatch(l -> l.getId().equals(command.elementId()));
        require(exists, "交互元素不在运行结果中");
        Map<String, Object> parameters = new LinkedHashMap<>();
        Object mappings = link.getConfig().get("parameterMappings");
        if (mappings instanceof Map<?, ?> map) {
            Object selectedValue = value;
            map.forEach((key, from) -> {
                require("$value".equals(from), "交互参数仅支持当前元素值");
                parameters.put(key.toString(), selectedValue);
            });
        }
        if ("REPORT_DRILL".equals(link.getLinkType())) {
            require(access.hasPermission("Admin:Designer:SysReport:Preview"), "无权预览钻取目标");
            String targetId = Objects.toString(link.getConfig().get("targetReportId"), "");
            require(!facade.requireReport(targetId).isDisabled(), "钻取目标已停用");
            return new ReportCommands.Target("REPORT_DRILL", null, targetId,
                    Objects.toString(link.getConfig().get("targetSheetId"), null), parameters);
        }
        var builder = UriComponentsBuilder.fromUriString(Objects.toString(link.getConfig().get("url")));
        parameters.forEach(builder::queryParam);
        return new ReportCommands.Target("URL", builder.build().encode().toUriString(), null, null, parameters);
    }
}
