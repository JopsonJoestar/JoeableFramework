package com.joeableframework.admin.logging;

import com.joeableframework.admin.modules.logging.convert.SysLogConvert;
import com.joeableframework.admin.modules.logging.domain.dto.param.SysLogPageQuery;
import com.joeableframework.admin.modules.logging.domain.entity.SysLog;
import com.joeableframework.admin.modules.logging.facade.impl.SysLogFacade;
import com.joeableframework.admin.modules.logging.filter.TraceIdFilter;
import com.joeableframework.admin.modules.logging.recorder.SysLogRecordService;
import com.joeableframework.admin.modules.logging.service.ISysLogService;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysUserDisplay;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.logging.SysLogRecord;
import com.joeableframework.core.logging.SysLogRecorder;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class SysLogTest {

    private final ISysLogService service = mock(ISysLogService.class);
    private final ISysUserService users = mock(ISysUserService.class);
    private final SysLogConvert convert = Mappers.getMapper(SysLogConvert.class);
    private final SysLogFacade facade = new SysLogFacade(service, users, convert);
    private final SysLogRecordService recorder = new SysLogRecordService(service, convert);

    @Test
    void mapsSnapshotWithoutOverwritingAuditFields() {
        var record = SysLogRecord.builder().moduleName("系统用户").operationName("新增用户")
                .operatorId("user").businessId("object").operationTime(LocalDateTime.of(2026, 2, 18, 3, 4))
                .durationMs(0L).durationReport("prepare\nprocess").httpMethod("POST").routePattern("/users")
                .success(false).businessResultCode(4000).httpStatusCode(200).exceptionType("java.lang.Exception")
                .traceId("trace").build();
        var log = convert.toEntity(record);
        assertThat(log).usingRecursiveComparison().comparingOnlyFields("moduleName", "operationName", "operatorId",
                "businessId", "operationTime", "durationMs", "durationReport", "httpMethod", "routePattern",
                "success", "httpStatusCode", "exceptionType", "traceId").isEqualTo(record);
        assertThat(log.getResultCode()).isEqualTo(record.getBusinessResultCode());
        assertThat(log.getSysLogId()).isNull();
        assertThat(log.getCreateTime()).isNull();
        assertThat(log.getCreateId()).isNull();
    }

    @Test
    void recordsBackgroundWorkAndLetsCoreHandleFailedWrites() {
        var job = SysLogRecord.builder().operationName("同步").operationTime(LocalDateTime.of(2026, 1, 1, 0, 0))
                .durationMs(100L).success(true).traceId("job-1").build();
        when(service.save(any(SysLog.class))).thenAnswer(call -> {
            SysLog entity = call.getArgument(0);
            assertThat(entity.getTraceId()).isEqualTo("job-1");
            assertThat(entity.getHttpMethod()).isNull();
            assertThat(entity.getRoutePattern()).isNull();
            assertThat(entity.getOperatorId()).isNull();
            return false;
        });
        assertThat(assertThrows(BusinessException.class, () -> recorder.save(job)).getCode()).isEqualTo(5101);
        var core = new SysLogRecorder(Runnable::run, recorder);
        assertDoesNotThrow(() -> core.record(job));
    }

    @Test
    void generatesRequestScopedIdsAndRestoresThePreviousValueOnFailure() throws Exception {
        var filter = new TraceIdFilter();
        var response = new MockHttpServletResponse();
        String original = MDC.get("traceId");
        try {
            MDC.remove("traceId");
            var ids = new HashSet<String>();
            for (int i = 0; i < 2; i++) {
                filter.doFilter(new MockHttpServletRequest(), response, (request, result) -> {
                    assertThat(MDC.get("traceId")).matches("[0-9a-f]{32}");
                    ids.add(MDC.get("traceId"));
                });
                assertThat(MDC.get("traceId")).isNull();
            }
            assertThat(ids).hasSize(2);
            MDC.put("traceId", "upstream");
            assertThrows(ServletException.class, () -> filter.doFilter(new MockHttpServletRequest(), response,
                    (request, result) -> {
                        assertThat(MDC.get("traceId")).isEqualTo("upstream");
                        MDC.put("traceId", "inner");
                        throw new ServletException("fail");
                    }));
            assertThat(MDC.get("traceId")).isEqualTo("upstream");
        } finally {
            if (original == null) {
                MDC.remove("traceId");
            } else {
                MDC.put("traceId", original);
            }
        }
    }

    @Test
    void mapsAnOperatorOncePerPageAndPreservesMissingOperatorIds() {
        var query = new SysLogPageQuery();
        var first = new SysLog();
        first.setOperatorId("USER");
        var deleted = new SysLog();
        deleted.setOperatorId("deleted");
        when(service.listPage(query)).thenReturn(new PageResult<>(List.of(first, deleted, new SysLog()), 12));
        when(users.listDisplayByIds(any())).thenReturn(List.of(new SysUserDisplay("user", "account", "姓名")));

        var page = facade.doPageGrid(query);
        assertThat(page.getTotal()).isEqualTo(12);
        assertThat(page.getItems()).extracting("operatorId").containsExactly("USER", "deleted", null);
        assertThat(page.getItems()).extracting("operatorCode").containsExactly("account", null, null);
        assertThat(page.getItems()).extracting("operatorName").containsExactly("姓名", null, null);
        verify(users).listDisplayByIds(any());
        verifyNoMoreInteractions(users);
    }

    @Test
    void loadsSingleDisplayForDetailAndSkipsAnonymousOperators() {
        var log = new SysLog();
        when(service.getOptById("log")).thenReturn(Optional.of(log));
        assertThat(facade.doGetById("log").getOperatorName()).isNull();
        verify(users).getDisplayById(null);
        log.setOperatorId("ABC");
        when(users.getDisplayById("ABC")).thenReturn(new SysUserDisplay("abc", "account", "姓名"));
        var detail = facade.doGetById("log");
        assertThat(detail.getOperatorId()).isEqualTo("ABC");
        assertThat(detail.getOperatorName()).isEqualTo("姓名");
        assertThat(detail.getOperatorCode()).isEqualTo("account");
        verify(users).getDisplayById("ABC");
        verifyNoMoreInteractions(users);
    }

    @Test
    void returnsNotFoundForMissingOrDeletedLogs() {
        when(service.getOptById("missing")).thenReturn(Optional.empty());
        assertThat(assertThrows(BusinessException.class, () -> facade.doGetById("missing")).getCode()).isEqualTo(4004);
        verify(service).getOptById("missing");
    }
}
