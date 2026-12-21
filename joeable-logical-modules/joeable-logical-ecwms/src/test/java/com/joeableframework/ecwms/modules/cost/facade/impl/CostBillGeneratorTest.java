package com.joeableframework.ecwms.modules.cost.facade.impl;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.CostGenerationEnum;
import com.joeableframework.ecwms.common.enums.CostStatusEnum;
import com.joeableframework.ecwms.common.enums.CostTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Currency;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRoleService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.cost.convert.CostConvert;
import com.joeableframework.ecwms.modules.cost.convert.CostItemConvert;
import com.joeableframework.ecwms.modules.cost.convert.CostItemRateConvert;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillManualParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CalculateContractParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CalculateGenerateParam;
import com.joeableframework.ecwms.modules.cost.domain.entity.Cost;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostItem;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostItemRate;
import com.joeableframework.ecwms.modules.cost.engine.CostCalculation;
import com.joeableframework.ecwms.modules.cost.engine.CostContext;
import com.joeableframework.ecwms.modules.cost.engine.CostLine;
import com.joeableframework.ecwms.modules.cost.engine.CostPeriod;
import com.joeableframework.ecwms.modules.cost.engine.CostQuote;
import com.joeableframework.ecwms.modules.cost.engine.rent.RentVersions;
import com.joeableframework.ecwms.modules.cost.facade.support.CostBillAccess;
import com.joeableframework.ecwms.modules.cost.facade.support.CostBillGenerator;
import com.joeableframework.ecwms.modules.cost.facade.support.CostBillWriter;
import com.joeableframework.ecwms.modules.cost.facade.support.CostManualBillLineBuilder;
import com.joeableframework.ecwms.modules.cost.service.ICostItemRateService;
import com.joeableframework.ecwms.modules.cost.service.ICostItemService;
import com.joeableframework.ecwms.modules.cost.service.ICostService;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobService;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.locner.service.ILocnerMoveService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobService;
import com.joeableframework.ecwms.modules.stock.ledger.StockLedger;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CostBillGeneratorTest {
    private final ICostService costs = mock(ICostService.class);
    private final ICostItemService items = mock(ICostItemService.class);
    private final ICostItemRateService snapshots = mock(ICostItemRateService.class);
    private final CostConvert costConvert = Mappers.getMapper(CostConvert.class);
    private final CostItemConvert itemConvert = Mappers.getMapper(CostItemConvert.class);
    private final CostItemRateConvert rateConvert = Mappers.getMapper(CostItemRateConvert.class);
    private final DataAccessScope access = mock(DataAccessScope.class);
    private final CostBillWriter writer = new CostBillWriter(access, costs, items, snapshots, mock(ICustomerService.class),
            costConvert, itemConvert, rateConvert, JsonMapper.builder().build());
    private final LocalDate date = LocalDate.of(2026, 1, 1);
    private final CostPeriod period = new CostPeriod(date, date.plusMonths(1));
    private final Warehouse warehouse = new Warehouse();
    private final CostContext context = new CostContext(new CostContract(), warehouse, new Currency(),
            List.of(), List.of());

    private Cost draft() {
        var bill = new Cost();
        bill.setCostId("B");
        bill.setCostContractId("C");
        bill.setCostType(CostTypeEnum.NORMAL);
        bill.setCostStatus(CostStatusEnum.DRAFT);
        bill.setDecimalPlaces(2);
        bill.setCurrencyCode("142");
        bill.setIeTag(CostDirectionEnum.INCOME);
        bill.setEventKey("initial");
        bill.setRequestHash("first");
        return bill;
    }

    private CostItem line(String key, String amount) {
        var item = new CostItem();
        item.setBillingKey(key);
        item.setGenerationType(CostGenerationEnum.AUTOMATIC);
        item.setCurrencyCode("142");
        item.setIeTag(CostDirectionEnum.INCOME);
        item.setAmount(new BigDecimal(amount));
        return item;
    }

    @Test
    void draftRepricingRetainsManualTotalAndEarlierExecutionKeys() {
        var bill = draft();
        var manual = line("manual", "250");
        manual.setGenerationType(CostGenerationEnum.MANUAL);
        when(items.listBillItems("B", false)).thenReturn(List.of(manual));
        when(costs.updateById(bill)).thenReturn(true);
        when(items.save(any())).thenReturn(true);
        when(snapshots.save(any())).thenReturn(true);
        var updated = line("auto", "200");
        var previous = line("auto", "300");
        previous.setCostItemId("old");
        previous.setCancelTime(date.atStartOfDay());
        previous.setRevisionNo(2);
        when(items.listLastRevisions(List.of("auto"))).thenReturn(List.of(previous));
        writer.save(warehouse, bill, "reprice", "hash1",
                List.of(new CostLine(updated, new CostItemRate(), List.of())));
        assertThat(bill.getIncomeAmount()).isEqualByComparingTo("450");
        assertThat(updated.getRevisionNo()).isEqualTo(3);
        assertThat(updated.getPreviousItemId()).isEqualTo("old");
        assertThat(updated.getGenerationType()).isEqualTo(CostGenerationEnum.RECALCULATED);
        assertThat(bill.getEventKey()).isEqualTo("initial");
        when(costs.getByExecution(eq("C"), any())).thenReturn(Optional.of(bill));
        assertThat(writer.replay("C", "initial", "first")).isSameAs(bill);
        assertThat(writer.replay("C", "reprice", "hash1")).isSameAs(bill);
        assertThatThrownBy(() -> writer.replay("C", "initial", "changed")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> writer.replay("C", "reprice", "changed")).isInstanceOf(BusinessException.class);
    }

    @Test
    void staleOpenAndInvalidContractsDoNotPreventAnotherContractFromBeingPosted() {
        var calculator = mock(CostCalculation.class);
        var target = mock(CostBillWriter.class);
        var billAccess = mock(CostBillAccess.class);
        var versions = mock(RentVersions.class);
        var counts = mock(LocnerCountGuard.class);
        var generator = new CostBillGenerator(target, billAccess, calculator, costConvert, costs, items, mock(StockLedger.class),
                versions, access, counts);
        var facade = new CalculateFacade(calculator, billAccess, generator, costConvert, itemConvert, rateConvert, counts);
        var batch = new CalculateGenerateParam();
        batch.setWarehouseId("W");
        batch.setContracts(List.of("stale", "open", "invalid", "valid").stream().map(id -> {
            var request = new CalculateContractParam();
            request.setDate(date);
            request.setCostContractId(id);
            request.setFingerprint("actual");
            request.setEventKey("K");
            return request;
        }).toList());
        var lines = List.of(new CostLine(line("auto", "100"), new CostItemRate(), List.of()));
        when(calculator.preview("stale", date)).thenReturn(new CostQuote(context, period, true,
                "different", lines, List.of(), List.of(), List.of()));
        when(calculator.preview("open", date)).thenReturn(new CostQuote(context, period, false,
                "actual", lines, List.of(), List.of(), List.of()));
        when(calculator.preview("invalid", date)).thenReturn(new CostQuote(context, period, true,
                "actual", lines, List.of(), List.of("计量资料缺失"), List.of()));
        when(calculator.preview("valid", date)).thenReturn(new CostQuote(context, period, true,
                "actual", lines, List.of(), List.of(), List.of()));
        var bill = draft();
        when(target.newBill(context, period)).thenReturn(bill);
        var rows = facade.doGenerate(batch);
        assertThat(rows).hasSize(4);
        assertThat(rows.get(0).getError()).contains("重新试算");
        assertThat(rows.get(1).getError()).contains("账期未结束");
        assertThat(rows.get(2).getError()).contains("计量资料缺失");
        assertThat(rows.get(3).getCostId()).isEqualTo("B");
        verify(versions).save(List.of());
        verify(target).save(any(), eq(bill), eq("GENERATE/valid/K"), any(), eq(lines));
    }

    @Test
    void agreedPricesAndExpenseProvidersRequireSeparateValidation() {
        var manual = new CostManualBillLineBuilder(itemConvert, rateConvert, JsonMapper.builder().build(), access,
                mock(ICustomerService.class), mock(ICustomerRoleService.class), mock(ILocinJobService.class),
                mock(ILocoutJobService.class), mock(ILocnerMoveService.class));
        var param = new BillManualParam();
        param.setAmount(new BigDecimal("4.125"));
        param.setDate(date);
        var bill = draft();
        assertThatThrownBy(() -> manual.line(context, bill, param, "K")).isInstanceOf(BusinessException.class)
                .hasMessageContaining("权限");
        when(access.hasPermission("Ecwms:Cost:Bill:ManualAmount")).thenReturn(true);
        assertThat(manual.line(context, bill, param, "K").item().getAmount()).isEqualByComparingTo("4.13");
        bill.setCostCustomerId("provider");
        bill.setIeTag(CostDirectionEnum.EXPENSE);
        assertThatThrownBy(() -> manual.line(context, bill, param, "K")).isInstanceOf(BusinessException.class)
                .hasMessageContaining("服务商");
        verifyNoInteractions(items, snapshots);
    }

    @Test
    void auditedBillCannotBeRepricedWithoutAdjustmentPermission() {
        var target = mock(CostBillWriter.class);
        var billAccess = mock(CostBillAccess.class);
        var calculator = mock(CostCalculation.class);
        var generator = new CostBillGenerator(target, billAccess, calculator, costConvert, costs, items, mock(StockLedger.class),
                mock(RentVersions.class), access, mock(LocnerCountGuard.class));
        context.currency().setDecimalPlaces(2);
        when(calculator.preview("C", date)).thenReturn(new CostQuote(context, period, true, "F",
                List.of(), List.of(), List.of(), List.of()));
        var existing = draft();
        existing.setCostStatus(CostStatusEnum.AUDITED);
        when(billAccess.normal("C", period)).thenReturn(existing);
        var param = new CalculateContractParam();
        param.setCostContractId("C");
        param.setDate(date);
        param.setFingerprint("F");
        param.setEventKey("test");
        assertThatThrownBy(() -> generator.generate("W", param)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("调整权限");
        verify(target, never()).save(any(), any(), any(), any(), any());
        verifyNoInteractions(items, snapshots);
    }
}
