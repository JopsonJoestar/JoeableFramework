package com.joeableframework.ecwms.modules.locin.facade.impl;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinAttachmentEnum;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.common.file.AttachmentFileAccess;
import com.joeableframework.ecwms.common.number.DocumentNumberGenerator;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.locin.convert.LocinJobAttachmentConvert;
import com.joeableframework.ecwms.modules.locin.convert.LocinJobTaskItemConvert;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinAttachmentParam;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrder;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrderItem;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinOrderAssignment;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinOrderProgress;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinTotalsCalculator;
import com.joeableframework.ecwms.modules.locin.service.ILocinOrderItemService;
import com.joeableframework.ecwms.modules.locin.service.ILocinOrderService;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LocinDocumentTest {

    @Test
    void attachmentUsesMetadataFromTheFileService() {
        var param = new LocinAttachmentParam();
        param.setSysFileId("file");
        param.setAttachmentType(LocinAttachmentEnum.DOCUMENT);
        var file = new AttachmentFileAccess.Metadata("invoice.txt", "text/plain", 41L);
        var convert = Mappers.getMapper(LocinJobAttachmentConvert.class);
        var row = convert.toRow(convert.toEntity("job", param, file));
        assertThat(row.getLocinJobId()).isEqualTo("job");
        assertThat(row.getSysFileId()).isEqualTo("file");
        assertThat(row.getAttachmentType()).isEqualTo(LocinAttachmentEnum.DOCUMENT);
        assertThat(row.getFileName()).isEqualTo("invoice.txt");
        assertThat(row.getContentType()).isEqualTo("text/plain");
        assertThat(row.getFileSize()).isEqualTo(41L);
    }

    @Test
    void taskDetailRetainsForcedCompletionAndShortage() {
        var row = task(100, 95, true);
        row.setShortQty(BigDecimal.valueOf(5));
        row.setForceId("operator");
        row.setForceTime(LocalDateTime.of(2026, 12, 17, 10, 30));
        var output = Mappers.getMapper(LocinJobTaskItemConvert.class).toRow(row);
        assertThat(output.getForced()).isTrue();
        assertThat(output.getShortQty()).isEqualByComparingTo("5");
        assertThat(output.getForceId()).isEqualTo("operator");
        assertThat(output.getForceTime()).isEqualTo(row.getForceTime());
    }

    @Test
    void validatesCombinedTasksAgainstCurrentQuotaAndOwner() {
        var items = mock(ILocinOrderItemService.class);
        var progress = mock(LocinOrderProgress.class);
        var assignment = new LocinOrderAssignment(mock(DataAccessScope.class), mock(ILocinOrderService.class), items, progress);
        var order = new LocinOrder();
        order.setLocinOrderId("order");
        order.setWarehouseId("wh");
        order.setEntrusterId("client");
        order.setLocinStatus(LocinStatusEnum.ASSIGNING);
        var job = new LocinJob();
        job.setWarehouseId("wh");
        job.setEntrusterId("client");
        var item = new LocinOrderItem();
        item.setLocinOrderItemId("line");
        item.setOrderQty(BigDecimal.valueOf(100));
        item.setQtyUnit("007");
        item.setSkuId("sku");
        item.setShipperId("owner");
        when(items.list(any())).thenReturn(List.of(item));
        when(progress.activeTasks(any())).thenReturn(Map.of("line", List.of(task(60, 65, false))));
        var tasks = List.of(task(20, 0, false), task(16, 0, false));
        tasks.forEach(task -> {
            task.setLocinOrderItemId("line");
            task.setShipperId("owner");
            task.setSkuId("sku");
        });
        assertThatThrownBy(() -> assignment.check(order, job, tasks)).isInstanceOf(BusinessException.class);
        tasks.getLast().setTaskQty(BigDecimal.valueOf(15));
        assignment.check(order, job, tasks);
        tasks.getLast().setShipperId("other");
        assertThatThrownBy(() -> assignment.check(order, job, tasks)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> assignment.check(null, job, tasks)).isInstanceOf(BusinessException.class);
    }

    @Test
    void allocatesOnlyUncommittedOrderQuantity() {
        var item = new LocinOrderItem();
        item.setOrderQty(BigDecimal.valueOf(100));
        assertThat(LocinOrderProgress.available(item, List.of())).isEqualByComparingTo("100");
        assertThat(LocinOrderProgress.available(item, List.of(task(60, 55, true)))).isEqualByComparingTo("40");
        assertThat(LocinOrderProgress.available(item, List.of(task(60, 65, false)))).isEqualByComparingTo("35");
        assertThat(LocinOrderProgress.available(item, List.of(task(60, 65, false), task(40, 30, false))))
                .isEqualByComparingTo("0");
        assertThat(LocinOrderProgress.available(item, List.of(task(60, 105, false)))).isEqualByComparingTo("0");
    }

    @Test
    void sumsByUnitAndNeverOffsetsAnotherTasksShortage() {
        var tasks = List.of(task(100, 105, false), task(100, 90, false), task(100, 95, true));
        var totals = LocinTotalsCalculator.job(tasks).getFirst();
        assertThat(totals.getPendingQty()).isEqualByComparingTo("10");
        assertThat(totals.getActQty()).isEqualByComparingTo("290");
        tasks.getFirst().setQtyUnit("035");
        var job = new LocinJob();
        LocinTotalsCalculator.fill(job, tasks);
        assertThat(job.getTotalQty()).isNull();
        assertThat(LocinTotalsCalculator.job(tasks)).hasSize(2);
    }

    @Test
    void numbersKeepWarehouseCaseAndNeverReusePreviousSequence() {
        var order = DocumentNumberGenerator.next("IN", "Wh-001", "Asia/Shanghai", prefix -> null);
        assertThat(order).matches("IN-Wh-001-[0-9]{8}-000001");
        var job = DocumentNumberGenerator.next("IJ", "w-2", "UTC", prefix -> prefix + "000099");
        assertThat(job).matches("IJ-w-2-[0-9]{8}-000100");
        assertThatThrownBy(() -> DocumentNumberGenerator.next("IJ", "x", "UTC", p -> p + "999999"))
                .isInstanceOf(BusinessException.class);
    }

    private LocinJobTaskItem task(long taskQty, long actQty, boolean forced) {
        var row = new LocinJobTaskItem();
        row.setTaskQty(BigDecimal.valueOf(taskQty));
        row.setActQty(BigDecimal.valueOf(actQty));
        row.setPutQty(BigDecimal.ZERO);
        row.setQtyUnit("007");
        row.setForced(forced);
        return row;
    }
}
