package com.joeableframework.core.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.util.StopWatch;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
        try (var context = application(null).run()) {
            assertTrue(context.getBeansOfType(SysLogRecorder.class).isEmpty());
            assertFalse(context.containsBean("joeableSysLogExecutor"));
            assertTrue(context.containsBean("applicationTaskExecutor"));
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
        SpringApplication application = application(record -> {
            daemonThread.set(Thread.currentThread().isDaemon());
            started.countDown();
            await(closeStarted);
            saved.add(record);
        });
        application.addListeners((ApplicationListener<ContextClosedEvent>) event -> closeStarted.countDown());

        SysLogRecord first = record("first");
        SysLogRecord second = record("second");
        try (var context = application.run()) {
            assertFalse(context.containsBean("sysLogAspect"));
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

    private static SpringApplication application(ISysLogRecordService recordService) {
        SpringApplication application = new SpringApplication(TestApplication.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setLogStartupInfo(false);
        application.setDefaultProperties(Map.of(
                "logging.level.root", "off", "logging.file.path", "", "spring.main.banner-mode", "off"));
        if (recordService != null) {
            application.addInitializers(context -> ((GenericApplicationContext) context)
                    .registerBean(ISysLogRecordService.class, () -> recordService));
        }
        return application;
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
    static class TestApplication {
    }
}
