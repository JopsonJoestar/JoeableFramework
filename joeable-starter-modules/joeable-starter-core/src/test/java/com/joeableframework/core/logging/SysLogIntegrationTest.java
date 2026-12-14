package com.joeableframework.core.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.security.LoginUserIdProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.ApplicationListener;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.util.StopWatch;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SysLogIntegrationTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " \t ")
    void rejectsBlankOperationNames(String operationName) {
        assertEquals("operationName must not be blank",
                assertThrows(IllegalArgumentException.class, () -> record(operationName)).getMessage());
    }

    @Test
    void requiresExplicitOperationTimeDurationAndOutcome() {
        LocalDateTime operationTime = LocalDateTime.now(ZoneOffset.UTC);
        var builder = SysLogRecord.builder()
                .operationName("任务执行")
                .operationTime(operationTime)
                .durationMs(0L)
                .success(false);

        assertEquals("operationTime",
                assertThrows(NullPointerException.class, () -> builder.operationTime(null).build()).getMessage());
        builder.operationTime(operationTime);
        assertEquals("durationMs",
                assertThrows(NullPointerException.class, () -> builder.durationMs(null).build()).getMessage());
        builder.durationMs(0L);
        assertEquals("success",
                assertThrows(NullPointerException.class, () -> builder.success(null).build()).getMessage());
    }

    @Test
    void enablesOperationLoggingOnlyWithAnApplicationService() {
        try (var context = application(WebApplicationType.NONE, null).run()) {
            assertTrue(context.getBeansOfType(SysLogRecorder.class).isEmpty());
            assertFalse(context.containsBean("joeableSysLogExecutor"));
            assertTrue(context.containsBean("applicationTaskExecutor"));
        }
    }

    @Test
    void capturesMvcOutcomesAndPersistsTheRequestSnapshotOnTheLogThread() throws Exception {
        BlockingQueue<SysLogRecord> saved = new LinkedBlockingQueue<>();
        SpringApplication application = application(WebApplicationType.SERVLET, record -> {
            assertNull(RequestContextHolder.getRequestAttributes());
            assertTrue(Thread.currentThread().getName().startsWith("joeable-sys-log-"));
            saved.add(record);
        });

        try (var context = application.run(); var client = HttpClient.newHttpClient()) {
            assertNotSame(context.getBean("applicationTaskExecutor"), context.getBean("joeableSysLogExecutor"));
            var executor = context.getBean("joeableSysLogExecutor", ThreadPoolTaskExecutor.class);
            assertEquals(1, executor.getCorePoolSize());
            assertEquals(1, executor.getMaxPoolSize());
            assertEquals(1024, executor.getQueueCapacity());

            LocalDateTime earliestOperationTime = LocalDateTime.now(ZoneOffset.UTC);
            var success = get(client, context, "/operations/role-1?token=private");
            assertEquals(200, success.statusCode());
            assertTrue(success.body().contains("role-1"));
            var successLog = take(saved);
            assertEquals("读取角色", successLog.getOperationName());
            assertEquals("权限", successLog.getModuleName());
            assertEquals("test-actor", successLog.getOperatorId());
            assertEquals("GET", successLog.getHttpMethod());
            assertEquals("/operations/{roleId}", successLog.getRoutePattern());
            assertTrue(successLog.getSuccess());
            assertEquals(0, successLog.getBusinessResultCode());
            assertTrue(successLog.getDurationMs() > 0);
            String report = successLog.getDurationReport();
            assertNotNull(report);
            assertTrue(report.contains("milliseconds"));
            assertTrue(report.contains("\n"));
            assertTrue(report.contains("读取权限"));
            assertTrue(report.indexOf("构建响应") > report.indexOf("读取权限"));
            assertFalse(report.contains("重叠阶段"));
            assertFalse(successLog.getOperationTime().isBefore(earliestOperationTime));
            assertFalse(successLog.getOperationTime().isAfter(LocalDateTime.now(ZoneOffset.UTC)));

            var mapper = context.getBean(JsonMapper.class);
            var failure = get(client, context, "/operations/business-failure");
            assertEquals(200, failure.statusCode());
            var failureBody = mapper.readTree(failure.body());
            assertEquals(4102, failureBody.path("code").asInt());
            assertEquals("记录已存在", failureBody.path("message").asString());
            var businessFailureLog = take(saved);
            assertFalse(businessFailureLog.getSuccess());
            assertEquals(4102, businessFailureLog.getBusinessResultCode());
            assertEquals(200, businessFailureLog.getHttpStatusCode());
            assertNull(businessFailureLog.getDurationReport());

            var response = get(client, context, "/operations/exception");
            assertEquals(200, response.statusCode());
            var exceptionBody = mapper.readTree(response.body());
            assertEquals(5101, exceptionBody.path("code").asInt());
            assertEquals("business exception", exceptionBody.path("message").asString());
            var exceptionLog = take(saved);
            assertFalse(exceptionLog.getSuccess());
            assertEquals(5101, exceptionLog.getBusinessResultCode());
            assertEquals(BusinessException.class.getName(), exceptionLog.getExceptionType());
            assertTrue(exceptionLog.getDurationMs() > 0);
            String exceptionReport = exceptionLog.getDurationReport();
            assertNotNull(exceptionReport);
            assertTrue(exceptionReport.contains("执行业务"));
            assertFalse(exceptionReport.contains("读取权限"));

            assertEquals(400, get(client, context, "/operations/http-failure").statusCode());
            var httpFailureLog = take(saved);
            assertFalse(httpFailureLog.getSuccess());
            assertEquals(400, httpFailureLog.getHttpStatusCode());
            assertEquals(0, httpFailureLog.getBusinessResultCode());

            assertEquals(503, get(client, context, "/operations/unavailable").statusCode());
            var unavailableLog = take(saved);
            assertFalse(unavailableLog.getSuccess());
            assertEquals(503, unavailableLog.getHttpStatusCode());

            assertEquals(200, get(client, context, "/operations/unannotated").statusCode());
            var blankNameResult = get(client, context, "/operations/blank-name");
            assertEquals(200, blankNameResult.statusCode());
            assertTrue(blankNameResult.body().contains("original result"));
            var blankNameFailure = get(client, context, "/operations/blank-name-failure");
            assertEquals(200, blankNameFailure.statusCode());
            var originalFailure = mapper.readTree(blankNameFailure.body());
            assertEquals(5108, originalFailure.path("code").asInt());
            assertEquals("任务执行失败", originalFailure.path("message").asString());

            var manualRecord = SysLogRecord.builder()
                    .operationName("后台操作")
                    .operationTime(LocalDateTime.now(ZoneOffset.UTC))
                    .businessId("ORD-1001")
                    .durationMs(0L)
                    .success(false)
                    .build();
            context.getBean(SysLogRecorder.class).record(manualRecord);
            assertSame(manualRecord, take(saved));
            assertEquals("ORD-1001", manualRecord.getBusinessId());
            assertEquals(0L, manualRecord.getDurationMs());
            assertNull(manualRecord.getDurationReport());
            assertFalse(manualRecord.getSuccess());
        }
    }

    @Test
    void restoresStageContextOnTheSameThread() {
        StopWatch outer = new StopWatch();
        StopWatch inner = new StopWatch();
        try (var outerContext = SysLogTimer.bind(outer)) {
            try (var innerContext = SysLogTimer.bind(inner)) {
                SysLogTimer.stage("内部阶段").close();
            }
            SysLogTimer.stage("外部阶段").close();
        }
        SysLogTimer.stage("范围外阶段").close();

        assertEquals(1, outer.getTaskCount());
        assertEquals("外部阶段", outer.lastTaskInfo().getTaskName());
        assertEquals(1, inner.getTaskCount());
        assertEquals("内部阶段", inner.lastTaskInfo().getTaskName());
    }

    @Test
    void drainsQueuedWritesOnContextClose() throws InterruptedException {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch closeStarted = new CountDownLatch(1);
        BlockingQueue<SysLogRecord> saved = new LinkedBlockingQueue<>();
        AtomicBoolean daemonThread = new AtomicBoolean();
        SpringApplication application = application(WebApplicationType.NONE, record -> {
            daemonThread.set(Thread.currentThread().isDaemon());
            started.countDown();
            await(closeStarted);
            saved.add(record);
        });
        application.addListeners((ApplicationListener<ContextClosedEvent>) event -> closeStarted.countDown());

        SysLogRecord first = record("first");
        SysLogRecord second = record("second");
        try (var context = application.run()) {
            assertTrue(context.getBeansOfType(SysLogAspect.class).isEmpty());
            SysLogRecorder recorder = context.getBean(SysLogRecorder.class);
            recorder.record(first);
            await(started);
            recorder.record(second);
        }
        assertSame(first, take(saved));
        assertSame(second, take(saved));
        assertTrue(daemonThread.get());
    }

    @Test
    void rejectsOverflowAndRateLimitsWarningsWithoutStoppingSubsequentWrites() throws InterruptedException {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        BlockingQueue<SysLogRecord> saved = new LinkedBlockingQueue<>();
        BlockingQueue<SysLogRecord> failed = new LinkedBlockingQueue<>();
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(1);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        executor.setAwaitTerminationSeconds(5);
        executor.initialize();
        SysLogRecorder recorder = new SysLogRecorder(executor, record -> {
            if (record.getOperationName().equals("first")) {
                started.countDown();
                await(release);
            }
            if (record.getOperationName().equals("failed")) {
                failed.add(record);
                throw new IllegalStateException("private database error");
            }
            saved.add(record);
        });
        Logger recorderLogger = (Logger) LoggerFactory.getLogger(SysLogRecorder.class);
        Level previousLevel = recorderLogger.getLevel();
        boolean previousAdditivity = recorderLogger.isAdditive();
        var warnings = new ListAppender<ILoggingEvent>();
        warnings.start();
        recorderLogger.addAppender(warnings);
        recorderLogger.setAdditive(false);
        recorderLogger.setLevel(Level.WARN);

        try {
            recorder.record(record("first"));
            await(started);
            recorder.record(record("queued"));
            recorder.record(record("overflow 1"));
            recorder.record(record("overflow 2"));
            release.countDown();
            assertEquals("first", take(saved).getOperationName());
            assertEquals("queued", take(saved).getOperationName());

            SysLogRecord failedRecord = record("failed");
            recorder.record(failedRecord);
            assertSame(failedRecord, take(failed));
            recorder.record(failedRecord);
            assertSame(failedRecord, take(failed));
            recorder.record(record("after failure"));
            assertEquals("after failure", take(saved).getOperationName());
            assertEquals(List.of("Operation log executor rejected a record",
                    "Could not save operation log (java.lang.IllegalStateException)"),
                    warnings.list.stream().map(ILoggingEvent::getFormattedMessage).toList());
        } finally {
            release.countDown();
            executor.shutdown();
            recorderLogger.detachAppender(warnings);
            recorderLogger.setLevel(previousLevel);
            recorderLogger.setAdditive(previousAdditivity);
            warnings.stop();
        }
    }

    private static SpringApplication application(WebApplicationType webType, ISysLogRecordService recordService) {
        SpringApplication application = new SpringApplication(TestApplication.class);
        application.setWebApplicationType(webType);
        application.setLogStartupInfo(false);
        application.setDefaultProperties(Map.of("server.port", 0, "server.address", "127.0.0.1",
                "logging.level.root", "off", "logging.file.path", "", "spring.main.banner-mode", "off",
                "server.tomcat.accesslog.enabled", false));
        application.addInitializers(context -> {
            GenericApplicationContext beans = (GenericApplicationContext) context;
            if (recordService != null) {
                beans.registerBean(ISysLogRecordService.class, () -> recordService);
            }
            beans.registerBean(LoginUserIdProvider.class, () -> () -> {
                var attributes = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
                return Optional.ofNullable(attributes.getRequest().getHeader("X-Test-Operator"));
            });
        });
        return application;
    }

    private static HttpResponse<String> get(HttpClient client, ConfigurableApplicationContext context, String path)
            throws Exception {
        int port = context.getEnvironment().getRequiredProperty("local.server.port", Integer.class);
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(5))
                .header("X-Test-Operator", "test-actor")
                .GET()
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static SysLogRecord record(String operationName) {
        return SysLogRecord.builder()
                .operationName(operationName)
                .operationTime(LocalDateTime.now(ZoneOffset.UTC))
                .durationMs(0L)
                .success(true)
                .build();
    }

    private static SysLogRecord take(BlockingQueue<SysLogRecord> records) throws InterruptedException {
        SysLogRecord record = records.poll(5, TimeUnit.SECONDS);
        assertNotNull(record, "Expected an operation log");
        return record;
    }

    private static void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(5, TimeUnit.SECONDS), "Timed out waiting for the log worker");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AssertionError(interrupted);
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    @Import(OperationController.class)
    static class TestApplication {
    }

    @RestController
    static class OperationController {

        @SysLog(value = "读取角色", module = "权限")
        @GetMapping("/operations/{roleId}")
        public R<String> success(@PathVariable("roleId") String roleId) throws InterruptedException {
            try (var stage = SysLogTimer.stage("读取权限")) {
                try (var overlapping = SysLogTimer.stage("重叠阶段")) {
                    Thread.sleep(Duration.ofMillis(20));
                }
            }
            try (var stage = SysLogTimer.stage("构建响应")) {
                return R.ok(roleId);
            }
        }

        @SysLog("业务失败")
        @GetMapping("/operations/business-failure")
        public R<Void> businessFailure() {
            return R.fail(ResultCode.DUPLICATE_RECORD);
        }

        @SysLog("业务异常")
        @GetMapping("/operations/exception")
        public R<Void> exception() throws InterruptedException {
            try (var stage = SysLogTimer.stage("执行业务")) {
                Thread.sleep(Duration.ofMillis(20));
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "business exception");
            }
        }

        @SysLog("HTTP 失败")
        @GetMapping("/operations/http-failure")
        public ResponseEntity<R<Void>> httpFailure() {
            return ResponseEntity.badRequest().body(R.ok());
        }

        @SysLog("服务不可用")
        @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
        @GetMapping("/operations/unavailable")
        public R<Void> unavailable() {
            return R.ok();
        }

        @GetMapping("/operations/unannotated")
        public R<Void> unannotated() {
            return R.ok();
        }

        @SysLog(" ")
        @GetMapping("/operations/blank-name")
        public R<String> blankName() {
            return R.ok("original result");
        }

        @SysLog("")
        @GetMapping("/operations/blank-name-failure")
        public R<Void> blankNameFailure() {
            throw new BusinessException(ResultCode.TASK_EXECUTION_FAILED);
        }
    }
}
