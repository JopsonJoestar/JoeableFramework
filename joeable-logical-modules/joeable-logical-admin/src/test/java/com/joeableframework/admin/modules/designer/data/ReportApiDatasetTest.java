package com.joeableframework.admin.modules.designer.data;

import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentMatchers;
import org.slf4j.MDC;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.http.*;
import java.net.http.HttpTimeoutException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.Flow;
import java.util.concurrent.atomic.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportApiDatasetTest {
    @Test void connectionTimeoutAndInterruptionKeepOriginalCauseAndExistingMessages() throws Exception {
        for (Exception failure : List.of(new HttpTimeoutException("timeout"), new ConnectException("refused"), new InterruptedException("cancelled"))) {
            var transport = mock(HttpClient.class);
            when(transport.send(any(HttpRequest.class), ArgumentMatchers.<HttpResponse.BodyHandler<byte[]>>any())).thenThrow(failure);
            var client = new ReportApiDataset(properties, transport);
            String expected = failure instanceof HttpTimeoutException ? "API 数据集查询超时"
                    : failure instanceof InterruptedException ? "API 数据集查询已中断" : "API 数据集连接失败";
            try {
                assertThatThrownBy(() -> client.query(dataset, Map.of())).isInstanceOf(BusinessException.class)
                        .hasMessage(expected).hasCause(failure);
                assertThat(Thread.currentThread().isInterrupted()).isEqualTo(failure instanceof InterruptedException);
                verify(transport, times(1)).send(any(HttpRequest.class), ArgumentMatchers.<HttpResponse.BodyHandler<byte[]>>any());
            } finally { Thread.interrupted(); }
        }
    }
    HttpServer server;
    String base;
    ExternalReportApiProperties properties;
    ReportApiDataset api;
    ReportDefinition.Dataset dataset;
    AtomicInteger calls;
    AtomicReference<Headers> headers;
    AtomicReference<String> requestBody;
    AtomicReference<String> response;
    AtomicInteger status;

    @BeforeEach void setup() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        base = "http://127.0.0.1:" + server.getAddress().getPort();
        calls = new AtomicInteger(); headers = new AtomicReference<>(); requestBody = new AtomicReference<>();
        response = new AtomicReference<>("[{\"amount\":12345678901234567890.123456789}]"); status = new AtomicInteger(200);
        server.createContext("/", exchange -> {
            calls.incrementAndGet(); headers.set(exchange.getRequestHeaders());
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = response.get().getBytes(StandardCharsets.UTF_8);
            if (status.get() == 302) exchange.getResponseHeaders().add("Location", base + "/redirected");
            exchange.sendResponseHeaders(status.get(), body.length); exchange.getResponseBody().write(body); exchange.close();
        });
        server.start();
        properties = new ExternalReportApiProperties(); properties.setAllowedBaseUrls(List.of(base + "/reports"));
        api = new ReportApiDataset(properties);
        dataset = new ReportDefinition.Dataset(); dataset.setProviderCode(ReportApiDataset.CODE);
        dataset.setConfig(new LinkedHashMap<>(Map.of("url", base + "/reports/orders", "method", "POST", "parameterMode", "JSON")));
    }
    @AfterEach void stop() { server.stop(0); SecurityContextHolder.clearContext(); MDC.clear(); }

    @Test void usesGenericJsonPreservesPrecisionAndNeverLeaksPlatformIdentity() {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated("user", "platform-secret", List.of()));
        MDC.put("requestId", "report-http-request");
        var amount = new BigDecimal("12345678901234567890.123456789");
        var parameters = new LinkedHashMap<String, Object>(); parameters.put("amount", amount); parameters.put("empty", null); parameters.put("name", "中文");
        assertThat(api.query(dataset, parameters).get(0).get("amount")).isEqualTo(amount);
        assertThat(requestBody.get()).contains(amount.toPlainString(), "\"empty\":null", "中文");
        assertThat(headers.get().getFirst("X-Request-Id")).matches("[0-9a-f]{32}");
        assertThat(headers.get().getFirst("Authorization")).isNull();
        assertThat(headers.get().getFirst("Cookie")).isNull();
        assertThat(headers.get().getFirst("X-Request-Id")).isNotEqualTo(MDC.get("requestId"));
        assertThat(calls).hasValue(1);
        response.set("{\"code\":401,\"success\":false}");
        assertThat(api.query(dataset, Map.of()).get(0)).containsEntry("success", false);
    }

    @Test void selectsObjectOrArrayAtConfiguredPathAndSupportsQueryArrays() {
        response.set("{\"payload\":{\"records\":[{\"name\":\"正常\"}]}}"); dataset.getConfig().put("resultPath", "payload.records");
        assertThat(api.query(dataset, Map.of()).get(0)).containsEntry("name", "正常");
        dataset.getConfig().put("resultPath", "payload.records[0]");
        assertThat(api.query(dataset, Map.of())).hasSize(1);
        assertThat(ReportApiDataset.queryString(Map.of("codes", List.of("A", "B")))).isEqualTo("codes=A&codes=B");
        dataset.getConfig().put("method", "GET"); dataset.getConfig().put("parameterMode", "QUERY");
        api.query(dataset, Map.of("name", "中文 &+")); assertThat(requestBody.get()).isEmpty();
    }

    @Test void allowlistIsEmptyByDefaultAndMatchesHostPortAndPathBoundaries() {
        properties.setAllowedBaseUrls(List.of());
        assertThatThrownBy(() -> api.query(dataset, Map.of())).hasMessageContaining("允许范围");
        properties.setAllowedBaseUrls(List.of(base + "/report"));
        assertThatThrownBy(() -> api.query(dataset, Map.of())).hasMessageContaining("允许范围");
        properties.setAllowedBaseUrls(List.of(base.replace("127.0.0.1", "localhost") + "/reports"));
        assertThatThrownBy(() -> api.query(dataset, Map.of())).hasMessageContaining("允许范围");
        assertThat(calls).hasValue(0);
    }

    @ParameterizedTest @ValueSource(strings = {"file:///secret", "//evil/reports", "http://user:pass@localhost/reports", "http://localhost/reports/../x", "http://localhost/reports/%2e%2e/x", "http://localhost/reports?token=x", "http://localhost/reports#x"})
    void rejectsUnsafeAddressesBeforeSending(String url) {
        dataset.getConfig().put("url", url);
        assertThatThrownBy(() -> api.query(dataset, Map.of())).isInstanceOf(BusinessException.class);
        assertThat(calls).hasValue(0);
    }

    @Test void rejectsLegacyInternalConfigurationAndEmbeddedCredentials() {
        dataset.getConfig().put("serviceId", "legacy-service");
        assertThatThrownBy(() -> ReportApiDataset.validateConfig(dataset)).hasMessageContaining("本地业务");
        dataset.getConfig().remove("serviceId"); dataset.getConfig().put("Authorization", "secret");
        assertThatThrownBy(() -> ReportApiDataset.validateConfig(dataset)).hasMessageContaining("不支持");
    }

    @Test void bindsCredentialsToTargetAndOnlyExposesReferenceAndDescription() throws Exception {
        var credential = new ExternalReportApiProperties.Credential(); credential.setBaseUrl(base + "/reports");
        credential.setType("BEARER"); credential.setValue("external-secret"); credential.setDescription("外部凭证");
        properties.getCredentials().put("partner", credential); dataset.getConfig().put("authRef", "partner");
        api.query(dataset, Map.of()); assertThat(headers.get().getFirst("Authorization")).isEqualTo("Bearer external-secret");
        credential.setType("API_KEY"); credential.setHeader("X-Api-Key");
        api.query(dataset, Map.of()); assertThat(headers.get().getFirst("X-Api-Key")).isEqualTo("external-secret");
        assertThat(headers.get().getFirst("Authorization")).isNull();
        assertThat(ReportApiDataset.JSON.writeValueAsString(api.authReferences())).contains("partner", "外部凭证").doesNotContain("external-secret", base);
        credential.setBaseUrl(base + "/other");
        assertThatThrownBy(() -> api.query(dataset, Map.of())).hasMessageContaining("不允许用于此目标");
        credential.setBaseUrl(base + "/reports"); credential.setHeader("Cookie");
        assertThatThrownBy(() -> api.query(dataset, Map.of())).hasMessageContaining("请求头无效");
        assertThat(calls).hasValue(2);
    }

    @ParameterizedTest @ValueSource(ints = {401, 403, 302, 503})
    void remoteHttpFailuresNeverTriggerPlatformLogoutOrRetry(int code) {
        status.set(code);
        assertThatThrownBy(() -> api.query(dataset, Map.of())).isInstanceOfSatisfying(BusinessException.class, error -> {
            assertThat(error.getCode()).isEqualTo(ResultCode.BUSINESS_RULE_VIOLATION.getCode());
        });
        assertThat(calls).hasValue(1);
    }

    @Test void rejectsMalformedNestedAndExcessiveRows() {
        for (String body : List.of("[", "{\"nested\":{}}", "[{\"x\":1,\"x\":2}]", "[{}] true")) {
            response.set(body); assertThatThrownBy(() -> api.query(dataset, Map.of())).isInstanceOf(BusinessException.class);
        }
        response.set("[" + String.join(",", Collections.nCopies(10001, "{}")) + "]");
        assertThatThrownBy(() -> api.query(dataset, Map.of())).hasMessageContaining("10000");
    }

    @Test void enforcesResponseSizeWhileReceiving() {
        var subscriber = new ReportApiDataset.LimitedBodySubscriber();
        var subscription = mock(Flow.Subscription.class); subscriber.onSubscribe(subscription);
        subscriber.onNext(List.of(ByteBuffer.allocate(ReportApiDataset.MAX_BYTES + 1)));
        assertThatThrownBy(() -> subscriber.getBody().toCompletableFuture().join()).hasCauseInstanceOf(ReportApiDataset.ResponseTooLargeException.class);
        verify(subscription).cancel();
    }
}
