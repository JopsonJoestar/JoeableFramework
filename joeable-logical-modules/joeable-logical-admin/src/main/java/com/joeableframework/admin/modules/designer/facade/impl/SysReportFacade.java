package com.joeableframework.admin.modules.designer.facade.impl;

import com.joeableframework.admin.modules.designer.engine.ReportException;

import cn.hutool.core.util.IdUtil;

import com.joeableframework.core.domain.page.PageResult;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.joeableframework.admin.modules.designer.application.ReportFiles;
import com.joeableframework.admin.modules.designer.application.ReportJson;
import com.joeableframework.admin.modules.designer.application.ReportRunner;
import com.joeableframework.admin.modules.designer.data.ReportApiDataset;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportCommands;
import com.joeableframework.admin.modules.designer.domain.dto.record.SysReportRow;
import com.joeableframework.admin.modules.designer.engine.ReportValues;
import com.joeableframework.admin.modules.designer.convert.*;
import com.joeableframework.admin.modules.designer.domain.dto.*;
import com.joeableframework.admin.modules.designer.domain.dto.param.SysReportPageQuery;
import com.joeableframework.admin.modules.designer.domain.entity.*;
import com.joeableframework.admin.modules.designer.domain.model.*;
import com.joeableframework.admin.modules.designer.engine.*;
import com.joeableframework.admin.modules.designer.facade.ISysReportFacade;
import com.joeableframework.admin.modules.designer.service.*;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.admin.modules.designer.data.ReportAccess;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.*;
import java.util.concurrent.TimeUnit;
import static com.joeableframework.admin.common.enums.AdminUniqueKeyEnum.REPORT_CODE;
import java.util.stream.Collectors;
import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

@Slf4j
@Service
@RequiredArgsConstructor
public class SysReportFacade implements ISysReportFacade {
    private final ISysReportService reports;
    private final ISysReportSheetService sheets;
    private final ISysReportDatasetService datasets;
    private final ISysReportDatasetFieldService fields;
    private final ISysReportDatasetParamService params;
    private final ISysReportLinkService links;
    private final SysReportConvert reportConvert;
    private final SysReportDatasetConvert datasetConvert;
    private final SysReportDatasetFieldConvert fieldConvert;
    private final SysReportDatasetParamConvert paramConvert;
    private final SysReportLinkConvert linkConvert;
    private final ObjectMapper json = ReportJson.createMapper();
    private final ReportDefinitionValidator validator;
    private final ReportFiles files;
    private final ReportAccess access;
    private final PlatformTransactionManager transactionManager;
    private final ReportRunner runner;

    @Override public PageResult<SysReportRow> doPageGrid(SysReportPageQuery query) {
        PageResult<SysReport> page = reports.listPage(query);
        return new PageResult<>(page.getItems().stream().map(reportConvert::toRow).toList(), page.getTotal());
    }

    @Override public ReportDefinition doGetById(String id) {
        SysReport report = requireReport(id);
        ReportDefinition definition = reportConvert.toDefinition(report);
        definition.setSheets(sheets.listByOwners(List.of(id)).stream().sorted(Comparator.comparingInt(SysReportSheet::getSortNo)).map(entity -> {
            ReportDefinition.Sheet sheet = read(entity.getDesignJson(), ReportDefinition.Sheet.class);
            sheet.setSysReportSheetId(entity.getSysReportSheetId()); sheet.setSheetName(entity.getSheetName());
            return sheet;
        }).toList());
        List<SysReportDataset> datasetRows = datasets.listByOwners(List.of(id)).stream().sorted(Comparator.comparingInt(SysReportDataset::getSortNo)).toList();
        List<String> datasetIds = datasetRows.stream().map(SysReportDataset::getSysReportDatasetId).toList();
        var fieldRows = fields.listByOwners(datasetIds).stream()
                .collect(Collectors.groupingBy(SysReportDatasetField::getSysReportDatasetId));
        var paramRows = params.listByOwners(datasetIds).stream()
                .collect(Collectors.groupingBy(SysReportDatasetParam::getSysReportDatasetId));
        definition.setDatasets(datasetRows.stream().map(entity -> {
            ReportDefinition.Dataset dataset = datasetConvert.toDefinition(entity);
            dataset.setConfig(object(entity.getConfigJson()));
            dataset.setFields(fieldRows.getOrDefault(entity.getSysReportDatasetId(), List.of()).stream()
                    .sorted(Comparator.comparingInt(SysReportDatasetField::getSortNo)).map(row -> {
                        ReportDefinition.Field field = fieldConvert.toDefinition(row);
                        field.setFormat(object(row.getFormatJson())); return field;
                    }).toList());
            dataset.setParams(paramRows.getOrDefault(entity.getSysReportDatasetId(), List.of()).stream()
                    .sorted(Comparator.comparingInt(SysReportDatasetParam::getSortNo)).map(row -> {
                        ReportDefinition.Param param = paramConvert.toDefinition(row);
                        param.setDefaultValue(ReportValues.typed(
                                row.getDefaultValue() == null ? null : read(row.getDefaultValue(), Object.class), param.getDataType()));
                        param.setControl(object(row.getControlJson())); return param;
                    }).toList());
            return dataset;
        }).toList());
        definition.setLinks(links.listByOwners(List.of(id)).stream().map(row -> {
            ReportDefinition.Link link = linkConvert.toDefinition(row);
            link.setConfig(object(row.getConfigJson())); return link;
        }).toList());
        require(requireReport(id).getVersion() == definition.getVersion(), "模板在读取期间发生变化，请重新加载");
        return definition;
    }

    @Override public ReportDefinition doSave(ReportDefinition input) {
        validator.validate(input);
        boolean creating = input.getSysReportId() == null;
        require(access.hasPermission(creating ? "Admin:Designer:SysReport:Create" : "Admin:Designer:SysReport:Design"), "无权保存报表");
        ReportDefinition previous = creating ? null : doGetById(input.getSysReportId());
        if (previous != null && previous.getVersion() != input.getVersion()) throw conflict();
        if (previous != null) validator.validateDatasetChanges(previous, input);
        if (previous != null && previous.isDisabled() != input.isDisabled()) require(access.hasPermission("Admin:Designer:SysReport:Enabled"), "无权修改模板启停状态");
        validateChangedSources(previous, input);
        ReportDefinition definition = json.convertValue(input, ReportDefinition.class);
        if (creating && !access.hasPermission("Admin:Designer:SysReport:Enabled")) definition.setDisabled(true);
        return new TransactionTemplate(transactionManager).execute(status -> {
            files.validate(definition, files.ids(previous));
            return saveDefinition(definition, creating, previous);
        });
    }

    // 只在数据源声明发生变化时检查提供器元数据，检查完成后再进入写事务。
    private void validateChangedSources(ReportDefinition previous, ReportDefinition input) {
        Map<String, ReportDefinition.Dataset> existing = new HashMap<>();
        if (previous != null) previous.getDatasets().forEach(ds -> existing.put(ds.getSysReportDatasetId(), ds));
        for (var ds : input.getDatasets()) {
            if (ReportApiDataset.matches(ds) || ReportJsonDataset.matches(ds)) continue;
            var old = existing.get(ds.getSysReportDatasetId());
            if (old != null && sameSource(old, ds)) continue;
            try {
                runner.validateDataset(ds);
            } catch (ReportValidationException ex) {
                throw ex;
            } catch (BusinessException ex) {
                throw new ReportValidationException(ex, "dataset", null, null, ds.getSysReportDatasetId(), "basic", null);
            }
        }
    }

    private static boolean sameSource(ReportDefinition.Dataset previous, ReportDefinition.Dataset next) {
        if (!Objects.equals(previous.getProviderCode(), next.getProviderCode()) ||
                !Objects.equals(previous.getConfig(), next.getConfig()) ||
                !Objects.equals(previous.getFields(), next.getFields()) ||
                previous.getParams().size() != next.getParams().size()) return false;
        for (int i = 0; i < previous.getParams().size(); i++) {
            var old = previous.getParams().get(i);
            var current = next.getParams().get(i);
            if (!Objects.equals(old.getParamCode(), current.getParamCode()) ||
                    !Objects.equals(old.getDataType(), current.getDataType()) ||
                    !Objects.equals(old.getControlType(), current.getControlType()) ||
                    !Objects.equals(old.getControl(), current.getControl()) ||
                    old.isRequired() != current.isRequired() ||
                    !Objects.equals(ReportValues.stored(old.getDefaultValue()),
                            ReportValues.stored(ReportValues.typed(current.getDefaultValue(), current.getDataType())))) return false;
        }
        return true;
    }

    private static ReportValidationException conflict() {
        return new ReportValidationException(new ReportException("模板已被其他用户修改，请重新加载后再保存"),
                "version", null, null, null, "version", null);
    }

    ReportDefinition saveDefinition(ReportDefinition definition, boolean creating) {
        return saveDefinition(definition, creating, null);
    }

    private ReportDefinition saveDefinition(ReportDefinition definition, boolean creating, ReportDefinition previous) {
        require(!reports.existsCode(definition.getReportCode(), definition.getSysReportId()), "模板编码已存在");
        if (creating) {
            if(definition.getSysReportId()==null)definition.setSysReportId(id());
            definition.setVersion(0);
            require(REPORT_CODE.write(() -> reports.save(reportConvert.toEntity(definition))), "模板新增失败");
        } else {
            if (!REPORT_CODE.write(() -> reports.updateAggregate(reportConvert.toEntity(definition), definition.getVersion()))) throw conflict();
            definition.setVersion(definition.getVersion() + 1);
        }
        String reportId = definition.getSysReportId();
        if (previous == null || !Objects.equals(previous.getSheets(), definition.getSheets())) {
            List<SysReportSheet> sheetRows = new ArrayList<>();
            for (int i = 0; i < definition.getSheets().size(); i++) {
                var sheet = definition.getSheets().get(i);
                sheetRows.add(new SysReportSheet().setSysReportSheetId(sheet.getSysReportSheetId()).setSysReportId(reportId)
                        .setSheetName(sheet.getSheetName()).setSortNo(i).setDesignJson(encode(sheet)));
            }
            sheets.saveSnapshot(List.of(reportId), sheetRows);
        }
        if (previous == null || !Objects.equals(previous.getDatasets(), definition.getDatasets())) {
            Set<String> datasetIds = new HashSet<>();
            datasets.listByOwners(List.of(reportId)).forEach(d -> datasetIds.add(d.getSysReportDatasetId()));
            List<SysReportDataset> datasetRows = new ArrayList<>();
            List<SysReportDatasetField> fieldRows = new ArrayList<>();
            List<SysReportDatasetParam> paramRows = new ArrayList<>();
            for (int i = 0; i < definition.getDatasets().size(); i++) {
                ReportDefinition.Dataset dataset = definition.getDatasets().get(i);
                datasetIds.add(dataset.getSysReportDatasetId());
                datasetRows.add(datasetConvert.toEntity(dataset).setSysReportId(reportId).setSortNo(i).setConfigJson(encode(dataset.getConfig())));
                for (int j = 0; j < dataset.getFields().size(); j++) {
                    var field = dataset.getFields().get(j);
                    fieldRows.add(fieldConvert.toEntity(field).setSysReportDatasetId(dataset.getSysReportDatasetId())
                            .setSortNo(j).setFormatJson(encode(field.getFormat())));
                }
                for (int j = 0; j < dataset.getParams().size(); j++) {
                    var param = dataset.getParams().get(j);
                    Object defaultValue = ReportValues.typed(param.getDefaultValue(), param.getDataType());
                    param.setDefaultValue(defaultValue);
                    // MySQL JSON 的浮点存储不能保留任意十进制精度，数字及数字数组按字符串保存。
                    Object storedDefault = ReportValues.stored(defaultValue);
                    paramRows.add(paramConvert.toEntity(param).setSysReportDatasetId(dataset.getSysReportDatasetId()).setSortNo(j)
                            .setDefaultValue(storedDefault == null ? null : encode(storedDefault)).setControlJson(encode(param.getControl())));
                }
            }
            fields.saveSnapshot(datasetIds, fieldRows);
            params.saveSnapshot(datasetIds, paramRows);
            datasets.saveSnapshot(List.of(reportId), datasetRows);
        }
        if (previous == null || !Objects.equals(previous.getLinks(), definition.getLinks())) {
            links.saveSnapshot(List.of(reportId), definition.getLinks().stream()
                    .map(link -> linkConvert.toEntity(link).setSysReportId(reportId).setConfigJson(encode(link.getConfig()))).toList());
        }
        log.info("报表模板保存完成 reportId={} version={}", reportId, definition.getVersion());
        return definition;
    }

    @Override public void doDelete(ReportCommands.Delete command) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            SysReport report = requireReport(command.sysReportId());
            require(reports.updateAggregate(report, command.version()), "模板版本已变化，请重新加载");
            List<String> datasetIds = datasets.listByOwners(List.of(command.sysReportId())).stream().map(SysReportDataset::getSysReportDatasetId).toList();
            fields.saveSnapshot(datasetIds, List.of()); params.saveSnapshot(datasetIds, List.of());
            datasets.saveSnapshot(List.of(command.sysReportId()), List.of());
            sheets.saveSnapshot(List.of(command.sysReportId()), List.of());
            links.saveSnapshot(List.of(command.sysReportId()), List.of());
            require(reports.deleteById(command.sysReportId()), "模板删除失败");
        });
        log.info("报表模板已逻辑删除 reportId={}", command.sysReportId());
    }

    @Override public void doSetState(ReportCommands.State command) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            SysReport report = requireReport(command.sysReportId());
            report.setDisabled(!command.enabled());
            require(reports.updateAggregate(report, command.version()), "模板版本已变化，请重新加载");
        });
    }
    SysReport requireReport(String id) {
        require(id != null && id.matches("[a-f0-9]{32}"), "模板标识无效");
        SysReport report = reports.getOptById(id).orElse(null);
        require(report != null, "报表模板不存在");
        return report;
    }
    private String encode(Object value) {
        try { return json.writeValueAsString(value); }
        catch (JacksonException ex) { throw new IllegalStateException("报表定义序列化失败", ex); }
    }
    private <T> T read(String value, Class<T> type) {
        try { return json.readValue(value, type); }
        catch (JacksonException ex) { throw new IllegalStateException("报表持久化配置损坏", ex); }
    }
    Map<String, Object> object(String value) {
        if (value == null) return new LinkedHashMap<>();
        try { return json.readValue(value, new TypeReference<>() {}); }
        catch (JacksonException ex) { throw new IllegalStateException("报表持久化配置损坏", ex); }
    }
    private static String id() { return IdUtil.simpleUUID(); }
}
