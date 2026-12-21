package com.joeableframework.ecwms.modules.locout.facade.impl;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.datascope.authorization.DataScopeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.locner.facade.impl.CountGuard;
import com.joeableframework.ecwms.modules.locner.service.ILocnerCountService;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobService;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.StockCapacity;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class OutboundScopeTest {

    private final IWarehouseService warehouses = mock(IWarehouseService.class);
    private final ILocnerCountService counts = mock(ILocnerCountService.class);
    private final StockCapacity capacity = mock(StockCapacity.class);
    private final IStockItemService stocks = mock(IStockItemService.class);
    private final ILocoutJobService jobs = mock(ILocoutJobService.class);
    private final BaseAccess access = new BaseAccess(null, null, null, null, null, null, warehouses, null);
    private final OutboundExecution execution = new OutboundExecution(access, capacity, new CountGuard(counts),
            jobs, stocks, null, null, null, null, null, null);

    private LoginUserDetails operator(Set<String> additional) {
        return LoginUserDetails.forSession("user", "tester", "拣货员", "identity", "org", "001004", "仓库",
                additional, "role", "002", "库管", Set.of("Ecwms:Locout:JobPick:Page"), DataScopeEnum.DEPARTMENT.getCode());
    }

    @Test
    void anotherWarehouseRequiresAnExplicitGrantAndBlindCountingStillBlocksItsReadsAndWrites() {
        var target = new Warehouse();
        target.setWarehouseId("W");
        target.setSysOrgCode("001005");
        when(warehouses.getOptById("W")).thenReturn(Optional.of(target));
        when(capacity.lockWarehouse("W")).thenReturn(target);
        try (var security = mockStatic(SecurityUtil.class)) {
            security.when(SecurityUtil::requireLoginUser).thenReturn(operator(Set.of()));
            assertThatThrownBy(() -> execution.readable("W")).isInstanceOf(BusinessException.class)
                    .hasMessageContaining("数据范围");
            security.when(SecurityUtil::requireLoginUser).thenReturn(operator(Set.of("001005")));
            assertThat(execution.readable("W")).isSameAs(target);
            when(counts.exists(any())).thenReturn(true);
            assertThatThrownBy(() -> execution.readable("W")).isInstanceOf(BusinessException.class)
                    .hasMessageContaining("盲盘");
            assertThatThrownBy(() -> execution.lock("W")).isInstanceOf(BusinessException.class)
                    .hasMessageContaining("盲盘");
        }
    }

    @Test
    void sourceMustBelongToTheJobAndItsBinCannotBeLockedForCounting() {
        var job = new LocoutJob();
        job.setWarehouseId("W");
        job.setEntrusterId("customer");
        var stock = new StockItem();
        stock.setWarehouseId("W");
        stock.setWareBinId("bin");
        stock.setEntrusterId("other");
        stock.setSysOrgCode("001004");
        when(stocks.getOptById("S")).thenReturn(Optional.of(stock));
        when(jobs.getOptById("J")).thenReturn(Optional.of(job));
        try (var security = mockStatic(SecurityUtil.class)) {
            security.when(SecurityUtil::requireLoginUser).thenReturn(operator(Set.of()));
            assertThatThrownBy(() -> execution.job("another", "J")).isInstanceOf(BusinessException.class);
            assertThatThrownBy(() -> execution.stock(job, "S")).isInstanceOf(BusinessException.class);
            stock.setEntrusterId("customer");
            assertThat(execution.stock(job, "S")).isSameAs(stock);
            when(counts.existsLockedBin("W", "bin")).thenReturn(true);
            assertThatThrownBy(() -> execution.stock(job, "S")).isInstanceOf(BusinessException.class)
                    .hasMessageContaining("冻结盘点");
        }
    }
}
