package com.joeableframework.admin.modules.designer.application;

import com.joeableframework.admin.modules.designer.engine.ReportException;

import cn.hutool.core.util.IdUtil;
import com.joeableframework.admin.modules.designer.dto.record.Provider;
import com.joeableframework.admin.modules.designer.dto.record.Snapshot;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.joeableframework.admin.modules.designer.data.ReportDataProvider;
import com.joeableframework.admin.modules.designer.data.ReportApiDataset;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportDatasetCommands;
import com.joeableframework.admin.modules.designer.engine.ReportJsonDataset;
import com.joeableframework.admin.modules.designer.domain.dto.record.ExpandedReport;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportDraftPreviewResult;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator;
import com.joeableframework.admin.modules.designer.engine.ReportEngine;
import com.joeableframework.admin.modules.designer.engine.ReportValues;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.admin.modules.designer.engine.ReportValidationException;
import com.joeableframework.admin.modules.designer.data.ReportAccess;
import com.joeableframework.security.util.SecurityUtil;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.concurrent.DelegatingSecurityContextCallable;
import org.springframework.stereotype.Component;
import org.springframework.util.StopWatch;
import java.util.*;
import java.util.concurrent.*;
import com.joeableframework.admin.modules.designer.data.ReportBuiltinTemplate;
import com.joeableframework.admin.modules.designer.data.ReportDataProvider.Action;
import org.springframework.security.access.AccessDeniedException;
import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

@Slf4j
@Component
public class ReportRunner {
    private final Map<String, ReportDataProvider> providers = new LinkedHashMap<>();
    private final ObjectMapper json = ReportJson.createMapper();
    private final ReportSnapshotStore snapshots;
    private final ReportEngine engine;
    private final ReportDefinitionValidator validator;
    private final ReportAccess access;
    private final ReportFonts fonts;
    private final ReportApiDataset api;
    private final ReportTemplateCatalog catalog;
    private final org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor executor;

    public ReportRunner(List<ReportDataProvider> providers, StringRedisTemplate redis,
                        ReportEngine engine, ReportDefinitionValidator validator, ReportAccess access, ReportFonts fonts, ReportApiDataset api, ReportTemplateCatalog catalog,
                        @org.springframework.beans.factory.annotation.Qualifier("reportQueryExecutor") org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor executor) {
        for (ReportDataProvider provider : providers) {
            if (ReportJsonDataset.CODE.equals(provider.code()) || ReportApiDataset.CODE.equals(provider.code()) || "designer.feign".equals(provider.code()) || provider.permission() == null || provider.permission().isBlank() || this.providers.putIfAbsent(provider.code(), provider) != null) {
                throw new IllegalStateException("报表数据提供器权限缺失或编码重复");
            }
        }
        this.snapshots = new ReportSnapshotStore(redis); this.engine = engine; this.validator = validator; this.access = access; this.fonts = fonts; this.api = api; this.catalog = catalog; this.executor = executor;
    }

    public List<Provider> providers() {
        return providers.values().stream().filter(p -> access.hasPermission(p.permission()))
                .map(p -> new Provider(p.code(), p.label(), p.fields(), p.parameters())).toList();
    }

    public void authorize(ReportDefinition definition) {
        for (var dataset : definition.getDatasets()) {
            if (ReportJsonDataset.matches(dataset) || ReportApiDataset.matches(dataset)) {
                require(access.hasPermission("Admin:Designer:SysReport:Preview"), "数据提供器权限已失效");
            } else {
                var provider = providers.get(dataset.getProviderCode());
                require(provider != null && access.hasPermission(provider.permission()), "数据提供器权限已失效");
            }
        }
    }

    public ExpandedReport run(ReportDefinition definition, Map<String, Map<String, Object>> input) {
        SecurityUtil.requireLoginUser();
        require(!definition.isDisabled(), "模板已停用，不能预览或打印");
        return runValidated(validator.validateForRun(definition, false), input, false);
    }

    public ExpandedReport runByCode(ReportDefinition definition, Map<String, Object> input) {
        SecurityUtil.requireLoginUser();
        require(!definition.isDisabled(), "模板已停用，不能预览或打印");
        boolean business = catalog.isBusiness(definition.getReportCode());
        if (!business && !access.hasPermission("Admin:Designer:SysReport:Preview")) {
            throw new AccessDeniedException("无权预览该模板");
        }
        var validated = validator.validateForRun(definition, false);
        if (business) {
            var dataset = requireBusinessSource(definition);
            for (var param : provider(dataset).parameters()) {
                if (param.isRequired()) {
                    require(input.containsKey(param.getParamCode()) && dataset.getParams().stream().anyMatch(declared ->
                                    declared.getParamCode().equals(param.getParamCode())
                                            && param.getParamCode().equals(ReportDefinitionValidator.parameterTarget(dataset, declared))),
                            "必须从业务入口传入参数：" + param.getParamName());
                }
            }
        }
        return runValidated(validated, ReportRuntimeParameters.distribute(definition, input), business);
    }

    private ExpandedReport runValidated(ReportDefinitionValidator.Validated validated, Map<String, Map<String, Object>> input, boolean business) {
        var definition = validated.definition();
        var result = calculate(definition, validated, input, IdUtil.simpleUUID(), business);
        snapshots.save(definition, result.report(), result.parameters(), result.allowedActions());
        log.info("报表运行完成 reportId={} runId={} sheets={}", definition.getSysReportId(), result.report().runId(), result.report().sheets().size());
        return result.report();
    }

    public ReportDraftPreviewResult previewDraft(ReportDefinitionValidator.Validated validated, Map<String, Map<String, Object>> input) {
        SecurityUtil.requireLoginUser();
        var report = calculate(validated.definition(), validated, input, null, false).report();
        var result = new ReportDraftPreviewResult(report.reportName(), report.sheets(), report.pagination());
        try {
            require(json.writeValueAsBytes(result).length <= 20 * 1024 * 1024, "报表运行结果超过 20MB 上限");
        } catch (JacksonException ex) {
            throw new IllegalStateException("草稿预览序列化失败", ex);
        }
        return result;
    }

    private record Calculation(ExpandedReport report, Map<String, Map<String, Object>> parameters, List<String> allowedActions) {}

    private Calculation calculate(ReportDefinition definition, ReportDefinitionValidator.Validated validated,
                                  Map<String, Map<String, Object>> input, String runId, boolean business) {
        Set<String> datasetIds = new HashSet<>();
        definition.getDatasets().forEach(d -> datasetIds.add(d.getSysReportDatasetId()));
        require(input != null && datasetIds.containsAll(input.keySet()), "运行参数包含未知数据集");
        Map<String, List<Map<String, Object>>> data = new LinkedHashMap<>();
        Map<String, Map<String, Object>> normalized = new LinkedHashMap<>();
        List<Prepared> prepared = new ArrayList<>();
        for (var dataset : definition.getDatasets()) {
            var current = prepare(dataset, input.getOrDefault(dataset.getSysReportDatasetId(), Map.of()));
            normalized.put(dataset.getSysReportDatasetId(), current.parameters());
            prepared.add(current);
        }
        List<String> actions = business ? businessActions(definition, prepared.get(0)) : null;
        // 所有数据集预校验完成后才允许业务取数。
        for (var current : prepared) data.put(current.dataset().getSysReportDatasetId(), fetch(current));
        var report = engine.expandValidated(runId, validated, data, normalized);
        fonts.validate(report.sheets());
        return new Calculation(report, normalized, actions);
    }

    public Snapshot snapshot(String runId) {
        Snapshot snapshot = snapshots.snapshot(runId);
        if (snapshot.allowedActions() == null) {
            authorize(snapshot.definition());
            for (var dataset : snapshot.definition().getDatasets()) {
                if (providers.containsKey(dataset.getProviderCode())) {
                    var prepared = prepare(dataset, snapshot.parameters().get(dataset.getSysReportDatasetId()));
                    prepared.provider().checkSnapshotAccess(prepared.query());
                }
            }
            return snapshot;
        }
        var definition = snapshot.definition();
        var dataset = requireBusinessSource(definition);
        var prepared = prepare(dataset, snapshot.parameters().get(dataset.getSysReportDatasetId()));
        var restricted = snapshot.restrictTo(businessActions(definition, prepared));
        requireAction(restricted, Action.PREVIEW);
        return restricted;
    }

    // 业务入口不接受替换数据源或额外挂载的取数任务。调用动作由实际提供器决定。
    private ReportDefinition.Dataset requireBusinessSource(ReportDefinition definition) {
        require(catalog.isBusiness(definition.getReportCode()) && definition.getDatasets().size() == 1,
                "业务模板与数据提供器不匹配");
        var dataset = definition.getDatasets().get(0);
        require(catalog.entry(definition.getReportCode()).getProviderCode().equals(dataset.getProviderCode()), "业务模板数据源与登记不符");
        return dataset;
    }

    private List<String> businessActions(ReportDefinition definition, Prepared prepared) {
        var actions = prepared.provider().businessActions(prepared.query());
        if (!actions.contains(Action.PREVIEW.name())) throw new AccessDeniedException("业务未授权预览该报表");
        return actions;
    }

    public void requireImageAccess(Snapshot snapshot) {
        if (snapshot != null && snapshot.allowedActions() != null) {
            requireAction(snapshot, Action.PREVIEW);
        } else if (!access.hasAnyPermission("Admin:Designer:SysReport:Page", "Admin:Designer:SysReport:Design", "Admin:Designer:SysReport:Preview",
                "Admin:Designer:SysReport:ExportPdf", "Admin:Designer:SysReport:Print")) {
            throw new AccessDeniedException("无权访问报表图片");
        }
    }

    public void requireAction(Snapshot snapshot, Action action) {
        boolean granted = snapshot.allowedActions() == null
                ? access.hasPermission(switch (action) {
                    case PREVIEW -> "Admin:Designer:SysReport:Preview";
                    case PRINT -> "Admin:Designer:SysReport:Print";
                    case EXPORT -> "Admin:Designer:SysReport:ExportPdf";
                })
                : snapshot.allowedActions().contains(action.name());
        if (!granted) throw new AccessDeniedException("当前入口未授权该报表操作");
    }

    public long expiresIn(String runId) { return snapshots.expiresIn(runId); }

    public ReportDatasetCommands.Description describe(ReportDefinition.Dataset dataset) {
        return describe(dataset, false);
    }

    public ReportDatasetCommands.Description describe(ReportDefinition.Dataset dataset, boolean validate) {
        require(dataset != null, "数据集配置不能为空");
        if (validate) validator.validateDataset(dataset);
        if (ReportJsonDataset.matches(dataset)) return ReportJsonDataset.describe(dataset);
        if (ReportApiDataset.matches(dataset)) {
            if (!validate) validator.validateDataset(dataset);
            return new ReportDatasetCommands.Description(dataset.getFields(), dataset.getParams(), List.of());
        }
        var provider = provider(dataset);
        if (validate) validateSource(dataset, provider, true);
        return new ReportDatasetCommands.Description(provider.fields(), provider.parameters(), List.of());
    }

    public List<ReportDatasetCommands.AuthReference> externalAuthReferences() { return api.authReferences(); }

    public List<String> remoteDependencies(ReportDefinition definition) {
        List<String> missing = new ArrayList<>();
        for (var dataset : definition.getDatasets()) {
            try {
                if (ReportApiDataset.matches(dataset)) api.validateTarget(dataset);
            } catch (BusinessException ex) {
                missing.add("远程数据源配置或权限不可用：" + dataset.getDatasetName());
            }
        }
        return missing;
    }

    public ReportDatasetCommands.Description parseApi(ReportDefinition.Dataset dataset, Map<String, Object> parameters) {
        require(dataset != null && ReportApiDataset.matches(dataset), "请选择 API 数据集");
        validateDataset(dataset);
        var prepared = prepare(dataset, parameters);
        var rows = query(prepared, () -> api.query(dataset, prepared.query()));
        return api.describe(dataset, rows);
    }

    public ReportDatasetCommands.Result preview(ReportDefinition.Dataset dataset, Map<String, Object> parameters) {
        StopWatch watch = new StopWatch();
        watch.setKeepTaskList(false);
        watch.start();
        validator.validateDataset(dataset);
        var rows = fetch(prepare(dataset, parameters));
        List<Map<String, Object>> sample = rows.stream().limit(10).map(row -> {
            Map<String, Object> result = new LinkedHashMap<>();
            row.forEach((key, value) -> result.put(key, ReportValues.stored(value)));
            return result;
        }).toList();
        watch.stop();
        return new ReportDatasetCommands.Result(dataset.getFields(), sample, watch.getTotalTimeMillis(), rows.size() > 10);
    }

    private ReportDataProvider provider(ReportDefinition.Dataset dataset) {
        var provider = providers.get(dataset.getProviderCode());
        require(provider != null && access.hasPermission(provider.permission()), "数据提供器不存在或无权调用：" + dataset.getProviderCode());
        return provider;
    }

    private record Prepared(ReportDefinition.Dataset dataset, ReportDataProvider provider,
                            Map<String, Object> parameters, Map<String, Object> query) {}

    public void validateDataset(ReportDefinition.Dataset dataset) {
        validator.validateDataset(dataset);
        if (!ReportJsonDataset.matches(dataset) && !ReportApiDataset.matches(dataset)) validateSource(dataset, provider(dataset), true);
    }

    private void validateSource(ReportDefinition.Dataset dataset, ReportDataProvider provider, boolean editing) {
        ReportDefinitionValidator.validateDeclaration(dataset, provider.fields(), provider.parameters(), editing);
    }

    private Prepared prepare(ReportDefinition.Dataset dataset, Map<String, Object> supplied) {
        require(supplied != null, "参数对象不能为空");
        boolean staticJson = ReportJsonDataset.matches(dataset);
        boolean apiSource = ReportApiDataset.matches(dataset);
        if (apiSource) {
            require(access.hasPermission("Admin:Designer:SysReport:Preview"), "无权查询 API 数据集");
            ReportApiDataset.validateConfig(dataset);
        }
        ReportDataProvider provider = staticJson || apiSource ? null : provider(dataset);
        if (provider != null) validateSource(dataset, provider, false);
        Set<String> names = new HashSet<>();
        Map<String, Object> parameters = new LinkedHashMap<>();
        for (var param : dataset.getParams()) {
            try {
                names.add(param.getParamCode());
                Object value = ReportValues.typed(supplied.containsKey(param.getParamCode()) ? supplied.get(param.getParamCode()) : param.getDefaultValue(), param.getDataType());
                ReportValues.required(value, param.isRequired(), param.getParamName());
                parameters.put(param.getParamCode(), value);
            } catch (BusinessException ex) {
                throw new ReportValidationException(ex, "dataset", null, null, dataset.getSysReportDatasetId(),
                        "params", param.getSysReportDatasetParamId());
            }
        }
        require(names.containsAll(supplied.keySet()), "运行包含未声明的参数");
        Map<String, Object> query = new LinkedHashMap<>();
        for (var param : dataset.getParams()) {
            String key = ReportDefinitionValidator.parameterTarget(dataset, param);
            require(!query.containsKey(key), "提供器参数映射重复");
            query.put(key, parameters.get(param.getParamCode()));
        }
        if (provider != null) {
            for (var param : provider.parameters()) {
                Object value = ReportValues.typed(query.getOrDefault(param.getParamCode(), param.getDefaultValue()), param.getDataType());
                ReportValues.required(value, param.isRequired(), param.getParamName());
                query.put(param.getParamCode(), value);
            }
        }
        return new Prepared(dataset, provider, parameters, query);
    }

    private List<Map<String, Object>> fetch(Prepared prepared) {
        var dataset = prepared.dataset();
        boolean staticJson = ReportJsonDataset.matches(dataset);
        boolean apiSource = ReportApiDataset.matches(dataset);
        Object selected = staticJson ? ReportJsonDataset.rows(dataset) : apiSource ? query(prepared, () -> api.query(dataset, prepared.query()))
                : ReportValues.path(query(prepared, () -> prepared.provider().query(prepared.query())), Objects.toString(dataset.getConfig().get("resultPath"), ""));
        List<?> rows = selected instanceof List<?> list ? list : selected instanceof Map<?, ?> map ? List.of(map) : null;
        require(rows != null && rows.size() <= ReportDefinitionValidator.MAX_DATA_ROWS, "数据提供器必须返回对象或不超过 10000 行的列表");
        List<Map<String, Object>> values = new ArrayList<>();
        for (int index = 0; index < rows.size(); index++) {
            require(rows.get(index) instanceof Map<?, ?>, "数据集行必须是对象");
            var row = (Map<?, ?>) rows.get(index);
            Map<String, Object> projected = new LinkedHashMap<>();
            for (var field : dataset.getFields()) {
                try {
                    if (!staticJson && !apiSource) require(row.containsKey(field.getFieldCode()), "数据中不存在字段：" + field.getFieldCode());
                    projected.put(field.getFieldCode(), staticJson ? ReportJsonDataset.value(row, field, index)
                            : ReportValues.typed(row.get(field.getFieldCode()), field.getDataType()));
                } catch (BusinessException ex) {
                    throw new ReportException("数据集 " + dataset.getDatasetName() + " 第 " + (index + 1) + " 条记录，字段 " + field.getFieldCode() + "：" + ex.getMessage());
                }
            }
            values.add(projected);
        }
        try { require(json.writeValueAsBytes(values).length <= 20 * 1024 * 1024, "数据集结果超过 20MB 上限"); }
        catch (JacksonException ex) { throw new IllegalStateException("数据集结果序列化失败", ex); }
        return values;
    }

    private <T> T query(Prepared prepared, Callable<T> action) {
        Future<T> future;
        try {
            future = executor.submit(new DelegatingSecurityContextCallable<>(action));
        } catch (RejectedExecutionException ex) {
            log.warn("报表数据查询任务提交被拒绝 event=TASK_REJECTED");
            throw new ReportException("报表数据查询繁忙，请稍后重试", ex);
        }
        try {
            return future.get(15, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            future.cancel(true);
            Thread.currentThread().interrupt();
            throw new ReportException("报表数据查询已中断", ex);
        } catch (TimeoutException ex) {
            future.cancel(true);
            throw new ReportException("报表数据提供器调用超时", ex);
        } catch (ExecutionException ex) {
            if (ReportApiDataset.matches(prepared.dataset())) {
                if (ex.getCause() instanceof ReportValidationException validation) throw validation;
                if (ex.getCause() instanceof BusinessException failure) {
                    log.warn("远程报表数据集查询失败 datasetId={} providerCode={} code={}", prepared.dataset().getSysReportDatasetId(), prepared.dataset().getProviderCode(), failure.getCode());
                    throw new ReportException(failure.getResultCode(), "数据集 " + prepared.dataset().getDatasetName() + "：" + failure.getMessage(), failure);
                }
                log.error("远程报表数据集查询异常 datasetId={}", prepared.dataset().getSysReportDatasetId(), ex.getCause());
                throw new ReportException("远程报表数据集查询失败：" + prepared.dataset().getDatasetName());
            }
            if (ex.getCause() instanceof BusinessException failure) throw failure;
            var provider = prepared.provider();
            log.error("报表数据提供器调用失败 providerCode={}", provider.code(), ex.getCause());
            throw new ReportException("报表数据提供器调用失败：" + provider.label());
        }
    }
}
