package com.joeableframework.ecwms.modules.locin.facade.impl;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinOrder;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinOrderItemAssembler;
import com.joeableframework.ecwms.modules.locin.service.ILocinOrderService;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class LocinOrderPrintTest {
    private static final String VIEW = "Ecwms:Locin:Order:GetById";
    private static final String PRINT = "Ecwms:Locin:Order:Print";
    private final DataAccessScope access = mock(DataAccessScope.class);
    private final ILocinOrderService orders = mock(ILocinOrderService.class);
    private final LocinOrderItemAssembler lines = mock(LocinOrderItemAssembler.class);
    private final LocinOrderFacade facade = new LocinOrderFacade(access, null, null, null, null, lines, null, null, orders, null);

    @Test
    void needsBothDocumentPermissionsBeforeAccessingAnOrder() {
        when(access.hasPermission(PRINT)).thenReturn(true);
        assertThatThrownBy(() -> facade.doPrint("order")).isInstanceOf(BusinessException.class);
        when(access.hasPermission(PRINT)).thenReturn(false);
        when(access.hasPermission(VIEW)).thenReturn(true);
        assertThatThrownBy(() -> facade.doCheckPrint("order")).isInstanceOf(BusinessException.class);
        verifyNoInteractions(orders, lines);
    }

    @Test
    void checksDeletionStatusAndScopeBeforeReturningOrReusingRows() {
        when(access.hasPermission(VIEW)).thenReturn(true);
        when(access.hasPermission(PRINT)).thenReturn(true);
        when(orders.getOptById("order")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> facade.doPrint("order")).isInstanceOf(BusinessException.class);
        var order = new LocinOrder();
        order.setCreateId("creator");
        order.setSysOrgCode("org");
        when(orders.getOptById("order")).thenReturn(Optional.of(order));
        order.setLocinStatus(LocinStatusEnum.DRAFT);
        assertThatThrownBy(() -> facade.doPrint("order")).hasMessageContaining("已审核");
        order.setLocinStatus(LocinStatusEnum.VOID);
        assertThatThrownBy(() -> facade.doCheckPrint("order")).hasMessageContaining("已审核");
        order.setLocinStatus(LocinStatusEnum.AUDITED);
        facade.doCheckPrint("order");
        order.setLocinStatus(LocinStatusEnum.ASSIGNED);
        facade.doCheckPrint("order");
        doThrow(new BusinessException(ResultCode.FORBIDDEN)).when(access).requireVisible("org", "creator");
        assertThatThrownBy(() -> facade.doPrint("order")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> facade.doCheckPrint("order")).isInstanceOf(BusinessException.class);
        verifyNoInteractions(lines);
    }
}
