package com.joeableframework.ecwms.modules.stock.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.stock.controller.*;
import com.joeableframework.ecwms.modules.stock.domain.StockReport.View;
import com.joeableframework.ecwms.modules.stock.domain.StockReport;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockReportQuery;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockReportResult;
import com.joeableframework.ecwms.modules.stock.facade.IStockReportFacade;
import com.joeableframework.ecwms.modules.stock.service.IStockEventItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockEventService;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.security.annotation.HasPermission;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class StockReportFacadeTest {
    private final StockReportQuery query = new StockReportQuery();
    private final Instant cutoff = Instant.parse("2026-03-09T16:00:00Z");

    @Test
    void localDaysIncludeBothEndpointsEvenWhenDaylightSavingStarts() {
        var zone = ZoneId.of("America/New_York");
        var snapshot = StockReportFacade.scope(StockReport.SNAPSHOT, View.DETAILS, query, zone, cutoff);
        assertThat(snapshot.getEndDate()).isEqualTo(LocalDate.of(2026, 3, 8));
        assertThat(Duration.between(snapshot.getStartTime(), snapshot.getEndTime())).isEqualTo(Duration.ofHours(23));
        assertThat(Duration.between(snapshot.getLoadStart(), snapshot.getLoadEnd())).isEqualTo(Duration.ofDays(1));
        var balance = StockReportFacade.scope(StockReport.BALANCE, View.SUMMARY, query, ZoneId.of("Asia/Shanghai"), cutoff);
        assertThat(balance.getStartDate()).isEqualTo(LocalDate.of(2026, 3, 1));
        assertThat(balance.getEndDate()).isEqualTo(LocalDate.of(2026, 3, 10));
        assertThat(balance.getLoadEnd()).isEqualTo(balance.getEndDate().plusDays(1).atStartOfDay());
    }

    @Test
    void customAgeBoundariesMustIncreaseAndPastAgingUsesEvents() {
        var zone = ZoneId.of("UTC");
        assertThat(StockReportFacade.scope(StockReport.AGING, View.DISTRIBUTION, query, zone, cutoff).getCurrent()).isTrue();
        query.setEndDate(LocalDate.of(2026, 1, 9));
        var scope = StockReportFacade.scope(StockReport.AGING, View.SUMMARY, query, zone, cutoff);
        assertThat(scope.getCurrent()).isFalse();
        assertThat(scope.getLimits()).containsExactly(30, 60, 90, 180, 365);
        query.setLimits(List.of(10, 20, 20, 30, 40));
        assertThatThrownBy(() -> StockReportFacade.scope(StockReport.AGING, View.DETAILS, query, zone, cutoff))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void pagesAfterNewPostingUseLedgerAtOriginalCutoff() {
        var access = mock(DataAccessScope.class);
        var warehouse = new Warehouse();
        warehouse.setTimeZone("Asia/Shanghai");
        warehouse.setWarehouseId("W");
        query.setWarehouseId("W");
        query.setCutoff(cutoff.toEpochMilli());
        query.setWarningDays(0);
        when(access.visibleWarehouse("W")).thenReturn(warehouse);
        var events = mock(IStockEventService.class);
        var items = mock(IStockEventItemService.class);
        var balances = mock(IStockItemService.class);
        var facade = new StockReportFacade(access, mock(), mock(LocnerCountGuard.class), events, items, balances);
        when(events.exists(any())).thenReturn(false, true);
        when(balances.listReport(eq(query), any())).thenReturn(new PageResult<>(List.of(), 2));
        when(items.listReport(eq(query), any())).thenReturn(new PageResult<>(List.of(), 2));
        StockReportResult first = facade.doPageGrid(StockReport.EXPIRY, query).getData();
        var totals = facade.doTotals(StockReport.EXPIRY, query).getData();
        assertThat(first.getCutoff()).isEqualTo(totals.getCutoff()).isEqualTo(query.getCutoff());
        assertThat(first.getToday()).isEqualTo(LocalDate.of(2026, 3, 10));
        verify(balances).listReport(eq(query), argThat(scope -> scope.getView() == View.SUMMARY));
        verify(items).listReport(eq(query), argThat(scope -> scope.getView() == View.TOTALS));
    }

    @Test
    void historicalBalancesKeepTheUnitAndPeriodAndRejectMisplacedAdjustmentFilters() {
        var zone = ZoneId.of("Asia/Shanghai");
        query.setStartDate(LocalDate.of(2026, 1, 2));
        query.setEndDate(LocalDate.of(2026, 1, 9));
        query.setMetric(StockReportQuery.Metric.GROSS);
        var scope = StockReportFacade.scope(StockReport.BALANCE, View.DETAILS, query, zone, cutoff);
        assertThat(scope.getCurrent()).isFalse();
        assertThat(scope.getMetric()).isEqualTo(StockReportQuery.Metric.GROSS);
        assertThat(scope.getStartTime().atZone(ZoneId.systemDefault()).toInstant())
                .isEqualTo(Instant.parse("2026-01-01T16:00:00Z"));
        assertThat(scope.getEndTime().atZone(ZoneId.systemDefault()).toInstant())
                .isEqualTo(Instant.parse("2026-01-09T16:00:00Z"));
        query.setAdjustment(StockReportQuery.Adjustment.GAIN);
        assertThatThrownBy(() -> StockReportFacade.scope(StockReport.BALANCE, View.SUMMARY, query, zone, cutoff))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> StockReportFacade.scope(StockReport.SNAPSHOT, View.DETAILS, query, zone, cutoff))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void blindCountingBlocksEveryReadBeforeAnyBalanceOrEventAccess() {
        var access = mock(DataAccessScope.class);
        var guard = mock(LocnerCountGuard.class);
        var events = mock(IStockEventService.class);
        var items = mock(IStockEventItemService.class);
        var balances = mock(IStockItemService.class);
        var warehouse = new Warehouse();
        warehouse.setWarehouseId("W");
        query.setWarehouseId("W");
        when(access.visibleWarehouse("W")).thenReturn(warehouse);
        doThrow(new IllegalStateException("blind")).when(guard).checkRead("W");
        var facade = new StockReportFacade(access, mock(), guard, events, items, balances);
        for (var report : StockReport.values()) {
            assertThatThrownBy(() -> facade.doPageGrid(report, query)).hasMessage("blind");
            assertThatThrownBy(() -> facade.doDetails(report, query)).hasMessage("blind");
            assertThatThrownBy(() -> facade.doTotals(report, query)).hasMessage("blind");
        }
        assertThatThrownBy(() -> facade.doDistribution(query)).hasMessage("blind");
        verifyNoInteractions(events, items, balances);
    }

    @Test
    void eachReadHasItsOwnPermissionAndBoundedInputs() throws Exception {
        var facade = mock(IStockReportFacade.class);
        var controllers = List.of(new StockInboundController(facade), new StockOutboundController(facade),
                new StockBalanceController(facade), new StockSnapshotController(facade),
                new StockAgingController(facade), new StockExpiryController(facade));
        for (Object controller : controllers) {
            var name = controller.getClass().getSimpleName().replace("Stock", "").replace("Controller", "");
            for (var method : controller.getClass().getDeclaredMethods()) {
                if (!method.isAnnotationPresent(GetMapping.class)) continue;
                var path = method.getAnnotation(GetMapping.class).value()[0].replace("/", "");
                assertThat(method.getAnnotation(HasPermission.class).value()).isEqualTo(
                        "Ecwms:Stock:" + name + ":" + Character.toUpperCase(path.charAt(0)) + path.substring(1));
            }
        }
        var mvc = standaloneSetup(controllers.toArray()).setControllerAdvice(new GlobalExceptionHandler())
                .defaultRequest(get("/").param("page", "1").param("pageSize", "20")).build();
        mvc.perform(get("/stock/snapshot/details")).andExpect(jsonPath("$.code").value(4000));
        mvc.perform(get("/stock/aging/distribution").param("warehouseId", "W").param("limits", "1,2,3"))
                .andExpect(jsonPath("$.code").value(4000));
        mvc.perform(get("/stock/expiry/page").param("warehouseId", "W").param("warningDays", "-1"))
                .andExpect(jsonPath("$.code").value(4000));
        verifyNoInteractions(facade);
        mvc.perform(get("/stock/expiry/page").param("warehouseId", "W").param("warningDays", "0"));
        verify(facade).doPageGrid(eq(StockReport.EXPIRY), argThat(q -> q.getWarningDays() == 0));
    }
}
