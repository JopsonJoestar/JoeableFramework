package com.joeableframework.ecwms.modules.analysis;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.ecwms.modules.analysis.controller.*;
import com.joeableframework.ecwms.modules.analysis.domain.AnalysisView;
import com.joeableframework.ecwms.modules.analysis.domain.dto.param.AnalysisQuery;
import com.joeableframework.ecwms.modules.analysis.facade.IAnalysisFacade;
import com.joeableframework.ecwms.modules.analysis.facade.impl.AnalysisFacade;
import com.joeableframework.ecwms.modules.analysis.facade.support.AnalysisPeriodResolver;
import com.joeableframework.ecwms.modules.analysis.facade.support.WorkspacePendingQuery;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.stock.service.IStockEventItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.security.annotation.HasPermission;
import com.joeableframework.security.authorization.MethodAuthorizationManager;
import com.joeableframework.security.principal.LoginUserDetails;
import org.aopalliance.intercept.MethodInvocation;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class AnalysisTest {
    private final AnalysisQuery query = new AnalysisQuery();
    private final Instant time = Instant.parse("2026-03-01T00:00:00Z");

    @Test
    void localDatesAndPreviousMonthStayIndependent() {
        var east = AnalysisPeriodResolver.resolve(AnalysisView.STOCK_TURNOVER, query, ZoneId.of("Asia/Shanghai"), time, true, true);
        var west = AnalysisPeriodResolver.resolve(AnalysisView.STOCK_TURNOVER, query, ZoneId.of("America/New_York"), time, true, true);
        assertThat(east.getEndDate()).isEqualTo(LocalDate.of(2026, 2, 28));
        assertThat(east.getStartDate()).isEqualTo(east.getEndDate().minusDays(29));
        assertThat(west.getEndDate()).isEqualTo(east.getEndDate().minusDays(1));
        query.setPeriod(AnalysisQuery.Period.PREVIOUS);
        var february = AnalysisPeriodResolver.resolve(AnalysisView.OPERATION_OVERVIEW, query, ZoneId.of("Asia/Shanghai"), time, true, true);
        assertThat(february.getPreviousStart()).isEqualTo(LocalDate.of(2026, 1, 1));
        query.setStartDate(LocalDate.of(2026, 1, 2));
        query.setEndDate(LocalDate.of(2026, 1, 9));
        var range = AnalysisPeriodResolver.resolve(AnalysisView.OPERATION_OVERVIEW, query, ZoneId.of("UTC"), time, true, true);
        assertThat(range.getPreviousStart()).isEqualTo(LocalDate.of(2025, 12, 25));
        query.setStartDate(east.getToday().plusDays(1));
        assertThatThrownBy(() -> AnalysisPeriodResolver.resolve(AnalysisView.STOCK_TREND, query, ZoneId.of("UTC"), time, true, true))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void analysisQueriesKeepTheTurnoverWindowAndOnlyJoinRequiredNodes() throws IOException {
        var configuration = new Configuration();
        for (var file : List.of("StockEventItemMapper.xml", "StockItemMapper.xml")) {
            var path = "mapper/stock/" + file;
            try (var input = Resources.getResourceAsStream(path)) {
                new XMLMapperBuilder(input, configuration, path, configuration.getSqlFragments()).parse();
            }
        }
        var turnover = sql(configuration, AnalysisView.STOCK_TURNOVER, "selectTurnover");
        assertThat(turnover).contains("ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW", "MIN(balance)",
                "COUNT(*) OVER()", "l.locout_load_id=e.biz_id", "l.warehouse_id=e.warehouse_id");
        assertThat(sql(configuration, AnalysisView.STOCK_TREND, "selectMovement"))
                .contains("GROUP BY o.qty_unit, dt").doesNotContain("sku_name", "OVER w");
        for (var view : List.of(AnalysisView.WORKSPACE_OVERVIEW, AnalysisView.WORKSPACE_TREND,
                AnalysisView.OPERATION_TREND)) {
            assertThat(sql(configuration, view, "selectOperations"))
                    .containsOnlyOnce("FROM w_stock_event e")
                    .doesNotContain("w_locout_job_pick_item", "w_locin_job_put_item", "w_locout_job_review_item");
        }
        assertThat(sql(configuration, AnalysisView.OPERATION_OVERVIEW, "selectOperations"))
                .containsOnlyOnce("FROM w_stock_event e").contains("prior_period", "w_locout_job_review_item");
    }

    private String sql(Configuration configuration, AnalysisView view, String statement) {
        var scope = AnalysisPeriodResolver.resolve(view, query, ZoneId.of("UTC"), time, true, true);
        return configuration.getMappedStatement(statement).getBoundSql(Map.of("q", query, "r", scope))
                .getSql().replaceAll("\\s+", " ");
    }

    @Test
    void blindWarehouseDoesNotReachAggregatesAndProfileHasNoImplicitAccess() {
        var access = mock(DataAccessScope.class);
        var warehouse = new Warehouse();
        warehouse.setTimeZone("Asia/Shanghai");
        warehouse.setWarehouseId("QA10");
        query.setWarehouseId("QA10");
        when(access.requireWarehouse("QA10")).thenReturn(warehouse);
        var guard = mock(LocnerCountGuard.class);
        var events = mock(IStockEventItemService.class);
        var stock = mock(IStockItemService.class);
        var facade = new AnalysisFacade(access, guard, mock(WorkspacePendingQuery.class), events, stock, mock(), mock(), mock());
        when(guard.isBlind("QA10")).thenReturn(true);
        for (var view : AnalysisView.values()) {
            if (!view.name().startsWith("COST_")) {
                var result = facade.doQuery(view, query).getData();
                assertThat(result.getRestricted()).isTrue();
                assertThat(result.getItems()).isEmpty();
            }
        }
        when(guard.isBlind("QA10")).thenReturn(false);
        assertThat(facade.doQuery(AnalysisView.WORKSPACE_OVERVIEW, query).getData().getItems()).isEmpty();
        verifyNoInteractions(events, stock);
    }

    @Test
    void overviewUsesOneActivityQueryPerViewAndPreservesWorkspacePermissions() {
        var access = mock(DataAccessScope.class);
        var warehouse = new Warehouse();
        warehouse.setTimeZone("Asia/Shanghai");
        warehouse.setWarehouseId("QA10");
        query.setWarehouseId("QA10");
        query.setCutoff(time.toEpochMilli());
        when(access.requireWarehouse("QA10")).thenReturn(warehouse);
        when(access.hasPermission("Ecwms:Stock:Inbound:Totals")).thenReturn(true);
        var events = mock(IStockEventItemService.class);
        when(events.listOperations(eq(query), any())).thenReturn(new PageResult<>(List.of(), 0L));
        var facade = new AnalysisFacade(access, mock(), mock(), events, mock(), mock(), mock(), mock());

        facade.doQuery(AnalysisView.WORKSPACE_OVERVIEW, query);
        facade.doQuery(AnalysisView.OPERATION_OVERVIEW, query);

        verify(events).listOperations(eq(query), argThat(r -> r.getView() == AnalysisView.WORKSPACE_OVERVIEW
                && r.getInbound() && !r.getOutbound() && r.getPreviousStart() == null));
        verify(events).listOperations(eq(query), argThat(r -> r.getView() == AnalysisView.OPERATION_OVERVIEW
                && r.getPreviousStart().equals(LocalDate.of(2026, 2, 28))));
        verifyNoMoreInteractions(events);
    }

    @Test
    void costAnalysisDoesNotInheritOtherPagePermissions() throws Exception {
        var user = mock(LoginUserDetails.class);
        when(user.isSessionPrincipal()).thenReturn(true);
        var method = mock(MethodInvocation.class);
        when(method.getMethod()).thenReturn(AnalysisCostController.class.getMethod("doOverview", AnalysisQuery.class));
        var manager = new MethodAuthorizationManager();
        for (String permission : List.of("Ecwms:Cost:Bill:Page", "Ecwms:Analysis:Operation:Overview",
                "Ecwms:Analysis:Cost:Page", "Ecwms:Analysis:Cost:Overview")) {
            var authentication = UsernamePasswordAuthenticationToken.authenticated(user, null,
                    List.of(new SimpleGrantedAuthority(permission)));
            assertThat(manager.authorize(() -> authentication, method).isGranted())
                    .isEqualTo("Ecwms:Analysis:Cost:Overview".equals(permission));
        }
    }

    @Test
    void endpointsRequireSeparateActionPermissionsAndValidateFilters() throws Exception {
        var facade = mock(IAnalysisFacade.class);
        var controllers = List.of(new AnalysisBinController(facade), new AnalysisCostController(facade),
                new AnalysisOperationController(facade), new AnalysisStockController(facade));
        int count = 0;
        for (var controller : controllers) {
            var name = controller.getClass().getSimpleName().replace("Analysis", "").replace("Controller", "");
            for (var method : controller.getClass().getDeclaredMethods()) {
                var mapping = method.getAnnotation(GetMapping.class);
                if (mapping == null) continue;
                String action = mapping.value()[0].substring(1);
                assertThat(method.getAnnotation(HasPermission.class).value()).isEqualTo(
                        "Ecwms:Analysis:" + name + ":" + Character.toUpperCase(action.charAt(0)) + action.substring(1));
                count++;
            }
        }
        assertThat(count).isEqualTo(14);
        var mvc = standaloneSetup(controllers.toArray()).setControllerAdvice(new GlobalExceptionHandler()).build();
        mvc.perform(get("/analysis/cost/page")).andExpect(jsonPath("$.code").value(4000));
        mvc.perform(get("/analysis/stock/expiry").param("warehouseId", "QA10").param("warningDays", "-1"))
                .andExpect(jsonPath("$.code").value(4000));
        verifyNoInteractions(facade);
    }
}
