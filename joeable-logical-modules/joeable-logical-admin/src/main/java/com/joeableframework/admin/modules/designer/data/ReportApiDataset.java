package com.joeableframework.admin.modules.designer.data;

import com.joeableframework.admin.modules.designer.engine.ReportException;

import tools.jackson.core.JacksonException;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportDatasetCommands;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.admin.modules.designer.engine.ReportJsonDataset;
import com.joeableframework.admin.modules.designer.engine.ReportValues;
import com.joeableframework.core.exception.BusinessException;
import org.slf4j.event.Level;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import com.joeableframework.core.domain.result.ResultCode;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import org.springframework.util.StopWatch;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;

import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

@Component
@EnableConfigurationProperties(ExternalReportApiProperties.class)
public class ReportApiDataset {
    public static final String CODE = "designer.api";
    public static final Set<String> CONFIG_KEYS = Set.of("url", "method", "parameterMode", "resultPath", "parameterMappings", "authRef");
    static final int MAX_BYTES = 20 * 1024 * 1024;
    static final ObjectMapper JSON = tools.jackson.databind.json.JsonMapper.builder()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS, DeserializationFeature.USE_BIG_INTEGER_FOR_INTS,
                    DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(tools.jackson.core.StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
    private final ExternalReportApiProperties properties;
    private final HttpClient http;

    @Autowired
    public ReportApiDataset(ExternalReportApiProperties properties) {
        this(properties, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3))
                .followRedirects(HttpClient.Redirect.NEVER).build());
    }

    ReportApiDataset(ExternalReportApiProperties properties, HttpClient http) {
        this.properties = properties; this.http = http;
    }

    public List<ReportDatasetCommands.AuthReference> authReferences() {
        return properties.getCredentials().entrySet().stream()
                .map(entry -> new ReportDatasetCommands.AuthReference(entry.getKey(), entry.getValue().getDescription())).toList();
    }

    public void validateTarget(ReportDefinition.Dataset dataset) {
        validateConfig(dataset);
        URI target = address(dataset.getConfig().get("url").toString());
        require(properties.getAllowedBaseUrls().stream().anyMatch(base -> within(target, address(base))), "外部 API 地址不在服务端允许范围内");
        String ref = Objects.toString(dataset.getConfig().get("authRef"), "");
        if (!ref.isBlank()) {
            var credential = properties.getCredentials().get(ref);
            require(credential != null, "外部 API 凭证引用不存在");
            require(within(target, address(credential.getBaseUrl())), "外部 API 凭证不允许用于此目标");
            require(Set.of("BEARER", "API_KEY").contains(Objects.toString(credential.getType(), "")), "外部 API 凭证类型无效");
            require(credential.getValue() != null && !credential.getValue().isBlank()
                    && !credential.getValue().contains("\r") && !credential.getValue().contains("\n"), "外部 API 凭证未配置或无效");
            if ("API_KEY".equals(credential.getType())) require(credential.getHeader() != null
                    && credential.getHeader().matches("[A-Za-z][A-Za-z0-9-]{0,99}")
                    && !Set.of("authorization", "cookie", "host", "content-length", "connection", "transfer-encoding", "upgrade",
                        "x-request-id").contains(credential.getHeader().toLowerCase(Locale.ROOT)), "外部 API 凭证请求头无效");
        }
    }

    private static URI address(String value) {
        try {
            URI uri = URI.create(value);
            require(Set.of("http", "https").contains(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null
                    && uri.getPort() <= 65535 && uri.getPort() != 0
                    && uri.getFragment() == null && uri.getRawQuery() == null && !uri.getRawPath().contains("%") && !uri.getRawPath().contains(";")
                    && uri.normalize().equals(uri), "外部 API 地址必须是有效的 HTTP(S) 地址，不含查询串、片段或编码路径");
            return uri;
        } catch (IllegalArgumentException | NullPointerException ex) { throw new ReportException("外部 API 地址无效", ex); }
    }

    private static boolean within(URI target, URI base) {
        String path = base.getPath().replaceAll("/+$", "");
        return target.getScheme().equalsIgnoreCase(base.getScheme()) && target.getHost().equalsIgnoreCase(base.getHost())
                && port(target) == port(base) && (target.getPath().equals(path) || target.getPath().startsWith(path + "/"));
    }

    private static int port(URI uri) { return uri.getPort() >= 0 ? uri.getPort() : "https".equals(uri.getScheme()) ? 443 : 80; }

    public static boolean matches(ReportDefinition.Dataset dataset) { return CODE.equals(dataset.getProviderCode()); }

    public static List<Object> source(ReportDefinition.Dataset dataset) {
        var config = dataset.getConfig();
        return Arrays.asList(config.get("url"), config.get("method"), config.get("parameterMode"), config.get("resultPath"), config.get("authRef"));
    }

    public static void validateConfig(ReportDefinition.Dataset dataset) {
        Map<String, Object> config = dataset.getConfig();
        require(config != null, "外部 API 数据集配置不能为空");
        require(!config.containsKey("serviceId") && !config.containsKey("path"), "旧内部 API 数据集请改选本地业务 数据集");
        require(CONFIG_KEYS.containsAll(config.keySet()), "外部 API 数据集配置包含不支持的内容");
        require(config.get("url") instanceof String url && url.length() <= 2048, "请填写外部 API 完整地址");
        address(config.get("url").toString());
        require(config.get("authRef") == null || config.get("authRef") instanceof String ref && ref.length() <= 100, "外部 API 凭证引用无效");
        require(Set.of("GET", "POST").contains(Objects.toString(config.get("method"), "")), "API 请求方式仅支持 GET 或 POST");
        require(Set.of("QUERY", "JSON").contains(Objects.toString(config.get("parameterMode"), "")), "API 参数位置仅支持 QUERY 或 JSON");
        require(!"GET".equals(config.get("method")) || "QUERY".equals(config.get("parameterMode")), "GET 请求必须使用 Query 参数");
        Object path = config.get("resultPath");
        require(path == null || path instanceof String text && (text.isBlank() || text.length() <= 255
                && text.matches("[A-Za-z_][A-Za-z0-9_]*(?:\\.[A-Za-z_][A-Za-z0-9_]*|\\[\\d{1,5}\\])*")), "API 数据路径无效");
        Object mappings = config.get("parameterMappings");
        require(mappings == null || mappings instanceof Map<?, ?>, "API 参数映射必须是对象");
        if (dataset.getParams() != null) {
            Set<String> names = new HashSet<>(), targets = new HashSet<>();
            for (var param : dataset.getParams()) {
                require(param != null && safeName(param.getParamCode()), "API 参数编码无效");
                names.add(param.getParamCode());
                Object target = mappings instanceof Map<?, ?> map ? map.get(param.getParamCode()) : null;
                require(target == null || target instanceof String, "API 参数映射无效");
                String name = target == null ? param.getParamCode() : (String) target;
                require(safeName(name) && targets.add(name), "API 参数映射无效或重复");
            }
            if (mappings instanceof Map<?, ?> map) require(names.containsAll(map.keySet()), "API 参数映射包含未声明的参数");
        }
        if (dataset.getFields() != null) for (var field : dataset.getFields()) {
            require(field != null && safeName(field.getFieldCode()), "API 字段必须是有效的单个字段名");
        }
    }

    public static boolean safeName(String value) {
        return value != null && value.matches("[A-Za-z_][A-Za-z0-9_]{0,49}")
                && !Set.of("__proto__", "prototype", "constructor").contains(value);
    }

    public ReportDatasetCommands.Description describe(ReportDefinition.Dataset dataset, List<Map<String, Object>> rows) {
        var description = ReportJsonDataset.describeRows(rows);
        return new ReportDatasetCommands.Description(description.fields(), dataset.getParams(), description.conflictingPaths());
    }

    public List<Map<String, Object>> query(ReportDefinition.Dataset dataset, Map<String, Object> parameters) {
        validateTarget(dataset);
        String query = "QUERY".equals(dataset.getConfig().get("parameterMode")) ? queryString(parameters) : "";
        URI uri = URI.create(dataset.getConfig().get("url").toString() + (query.isEmpty() ? "" : "?" + query));
        String requestId = cn.hutool.core.util.IdUtil.simpleUUID();
        var request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(15)).header(HttpHeaders.ACCEPT, "application/json")
                .header("X-Request-Id", requestId);
        String ref = Objects.toString(dataset.getConfig().get("authRef"), "");
        if (!ref.isBlank()) {
            var credential = properties.getCredentials().get(ref);
            request.header("BEARER".equals(credential.getType()) ? HttpHeaders.AUTHORIZATION : credential.getHeader(),
                    "BEARER".equals(credential.getType()) ? "Bearer " + credential.getValue() : credential.getValue());
        }
        StopWatch watch = new StopWatch();
        watch.setKeepTaskList(false);
        watch.start();
        Integer status = null;
        String outcome = "ERROR";
        try {
            if ("POST".equals(dataset.getConfig().get("method"))) {
                request.header(HttpHeaders.CONTENT_TYPE, "application/json")
                        .POST("JSON".equals(dataset.getConfig().get("parameterMode"))
                                ? HttpRequest.BodyPublishers.ofByteArray(JSON.writeValueAsBytes(parameters)) : HttpRequest.BodyPublishers.noBody());
            } else request.GET();
            HttpResponse<byte[]> response = http.send(request.build(), info -> new LimitedBodySubscriber());
            status = response.statusCode();
            outcome = status >= 200 && status < 300 ? "PARSE_ERROR" : "HTTP_FAILURE";
            require(response.statusCode() != 401 && response.statusCode() != 403, "外部 API 认证或授权失败（HTTP " + response.statusCode() + "）");
            require(response.statusCode() >= 200 && response.statusCode() < 300, "外部 API 返回 HTTP " + response.statusCode());
            Object raw = JSON.readValue(response.body(), Object.class);
            var records = ReportJsonDataset.records(ReportValues.path(raw, Objects.toString(dataset.getConfig().get("resultPath"), "")), "外部 API");
            outcome = "COMPLETE";
            return records;
        } catch (HttpTimeoutException ex) {
            LoggerFactory.getLogger(getClass()).warn("报表API查询超时 datasetId={} requestId={}", dataset.getSysReportDatasetId(), requestId, ex);
            throw new ReportException(ResultCode.BUSINESS_RULE_VIOLATION, "API 数据集查询超时", ex);
        } catch (JacksonException ex) {
            LoggerFactory.getLogger(getClass()).warn("报表API响应解析失败 datasetId={} requestId={}", dataset.getSysReportDatasetId(), requestId, ex);
            throw new ReportException(ResultCode.BUSINESS_RULE_VIOLATION, "API 数据集响应不是有效的 JSON", ex);
        } catch (IOException ex) {
            LoggerFactory.getLogger(getClass()).warn("报表API连接或读取失败 datasetId={} requestId={}", dataset.getSysReportDatasetId(), requestId, ex);
            for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
                if (cause instanceof ResponseTooLargeException) throw new ReportException(ResultCode.BUSINESS_RULE_VIOLATION, "API 数据集响应超过 20MB 上限", ex);
            }
            throw new ReportException(ResultCode.BUSINESS_RULE_VIOLATION, "API 数据集连接失败", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            outcome = "INTERRUPTED";
            LoggerFactory.getLogger(getClass()).warn("报表API查询被中断 datasetId={} requestId={}", dataset.getSysReportDatasetId(), requestId, ex);
            throw new ReportException(ResultCode.BUSINESS_RULE_VIOLATION, "API 数据集查询已中断", ex);
        } finally {
            watch.stop();
            LoggerFactory.getLogger(getClass()).atLevel("COMPLETE".equals(outcome) ? Level.INFO : Level.WARN).log("报表API调用结束 event=REPORT_HTTP_END datasetId={} requestId={} method={} target={} httpStatus={} result={} costMs={}",
                    dataset.getSysReportDatasetId(), requestId, dataset.getConfig().get("method"),
                    uri.getScheme() + "://" + uri.getHost() + (uri.getPort() < 0 ? "" : ":" + uri.getPort()) + uri.getRawPath(),
                    status, outcome, watch.getTotalTimeMillis());
        }
    }

    static String queryString(Map<String, Object> parameters) {
        List<String> pairs = new ArrayList<>();
        parameters.forEach((name, value) -> {
            if (value != null) for (Object item : value instanceof List<?> list ? list : List.of(value)) {
                String text = item instanceof BigDecimal decimal ? decimal.toPlainString() : item.toString();
                pairs.add(URLEncoder.encode(name, StandardCharsets.UTF_8) + "=" + URLEncoder.encode(text, StandardCharsets.UTF_8));
            }
        });
        return String.join("&", pairs);
    }

    static final class LimitedBodySubscriber implements HttpResponse.BodySubscriber<byte[]> {
        private final HttpResponse.BodySubscriber<byte[]> delegate = HttpResponse.BodySubscribers.ofByteArray();
        private Flow.Subscription subscription;
        private long received;
        @Override public CompletionStage<byte[]> getBody() { return delegate.getBody(); }
        @Override public void onSubscribe(Flow.Subscription subscription) { this.subscription = subscription; delegate.onSubscribe(subscription); }
        @Override public void onNext(List<ByteBuffer> items) {
            received += items.stream().mapToLong(ByteBuffer::remaining).sum();
            if (received > MAX_BYTES) {
                subscription.cancel();
                delegate.onError(new ResponseTooLargeException());
            } else delegate.onNext(items);
        }
        @Override public void onError(Throwable error) { delegate.onError(error); }
        @Override public void onComplete() { delegate.onComplete(); }
    }

    static final class ResponseTooLargeException extends IOException {}

}
