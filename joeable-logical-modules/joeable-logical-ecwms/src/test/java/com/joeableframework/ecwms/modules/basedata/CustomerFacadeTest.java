package com.joeableframework.ecwms.modules.basedata;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.convert.CustomerBankConvert;
import com.joeableframework.ecwms.modules.basedata.convert.CustomerContactConvert;
import com.joeableframework.ecwms.modules.basedata.convert.CustomerConvert;
import com.joeableframework.ecwms.modules.basedata.convert.CustomerRelationConvert;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerBankParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerBankSaveParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerContactParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerContactSaveParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerRelationParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerBank;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerContact;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRole;
import com.joeableframework.ecwms.modules.basedata.facade.impl.CustomerFacade;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerBankService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerContactService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRelationService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRoleService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IExtFieldConfigService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseEntrusterService;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CustomerFacadeTest {

    private final ICustomerService customers = mock(ICustomerService.class);
    private final ICustomerRoleService roles = mock(ICustomerRoleService.class);
    private final ICustomerBankService banks = mock(ICustomerBankService.class);
    private final ICustomerContactService contacts = mock(ICustomerContactService.class);
    private final ICustomerRelationService relations = mock(ICustomerRelationService.class);
    private final ISkuService skus = mock(ISkuService.class);
    private final DataAccessScope access = mock(DataAccessScope.class);
    private final CustomerFacade facade = new CustomerFacade(customers, roles, contacts, banks, relations,
            mock(IWarehouseEntrusterService.class), skus, mock(IExtFieldConfigService.class), access, mock(), mock(),
            Mappers.getMapper(CustomerConvert.class), Mappers.getMapper(CustomerContactConvert.class),
            Mappers.getMapper(CustomerBankConvert.class), Mappers.getMapper(CustomerRelationConvert.class));

    private Customer existing() {
        var customer = new Customer();
        customer.setCustomerId("A");
        customer.setCustomerCode("a01");
        customer.setVersion(2L);
        customer.setSysOrgCode("0101");
        customer.setEnabled(true);
        when(customers.getByIdForUpdate("A")).thenReturn(Optional.of(customer));
        when(customers.getOptById("A")).thenReturn(Optional.of(customer));
        when(access.requireOrgCode("org")).thenReturn("0101");
        when(customers.updateById(customer)).thenReturn(true);
        var role = new CustomerRole();
        role.setCustomerId("A");
        role.setCustomerType(CustomerTypeEnum.ENTRUSTER);
        when(roles.listByCustomerIds(List.of("A"))).thenReturn(List.of(role));
        return customer;
    }

    private CustomerUpdateParam update() {
        var request = new CustomerUpdateParam();
        request.setCustomerId("A");
        request.setVersion(2L);
        request.setSysOrgId("org");
        request.setCustomerCode("a01");
        request.setCustomerName("New");
        request.setCustomerTypes(List.of(CustomerTypeEnum.ENTRUSTER));
        return request;
    }

    @Test
    void createsRolesAndOwnGoodsInOneOperation() {
        var param = new CustomerCreateParam();
        param.setCustomerTypes(List.of(CustomerTypeEnum.ENTRUSTER, CustomerTypeEnum.SHIPPER));
        var self = new CustomerRelationParam();
        self.setOwn(true);
        self.setCustomerType(CustomerTypeEnum.SHIPPER);
        param.setRelations(List.of(self));
        when(access.hasPermission("Ecwms:BaseData:Customer:Relation")).thenReturn(true);
        when(customers.save(any())).thenAnswer(invocation -> {
            invocation.<Customer>getArgument(0).setCustomerId("A");
            return true;
        });
        when(roles.save(any())).thenReturn(true);
        when(roles.existsByCustomerIdAndCustomerType(any(), any())).thenReturn(true);
        when(relations.save(any())).thenReturn(true);
        facade.doCreate(param);
        verify(roles, times(2)).save(any());
        verify(relations).save(argThat(r -> r.getEntrusterId().equals("A") && r.getCustomerId().equals("A")));
    }

    @Test
    void rejectsParentCycleAndStaleVersion() {
        existing();
        var parent = new Customer();
        parent.setCustomerId("B");
        parent.setEnabled(true);
        parent.setParentCustomerId("A");
        when(customers.getByIdForUpdate("B")).thenReturn(Optional.of(parent));
        var param = update();
        param.setParentCustomerId("B");
        assertEquals(ResultCode.INVALID_ARGUMENT, assertThrows(BusinessException.class,
                () -> facade.doUpdateById(param)).getResultCode());
        param.setVersion(0L);
        assertEquals(ResultCode.VERSION_CONFLICT, assertThrows(BusinessException.class,
                () -> facade.doUpdateById(param)).getResultCode());
        verify(customers, never()).updateById(any());
    }

    @Test
    void cannotRevokeReferencedRole() {
        existing();
        var param = update();
        param.setCustomerTypes(List.of(CustomerTypeEnum.CARRIER));
        when(skus.existsByEntrusterId("A")).thenReturn(true);
        assertEquals(ResultCode.RELATED_DATA_EXISTS, assertThrows(BusinessException.class,
                () -> facade.doUpdateById(param)).getResultCode());
        verify(roles, never()).deleteById(any());
    }

    @Test
    void omitsUnauthorizedChildrenAndLeavesThemUnchanged() {
        existing();
        var detail = facade.doGetById("A");
        assertNull(detail.getBanks());
        assertNull(detail.getContacts());
        facade.doUpdateById(update());
        verifyNoInteractions(banks, contacts, relations);
    }

    @Test
    void bankSwitchOnlyAffectsOneCurrencyAndNeverPersistsMask() {
        existing();
        when(access.hasPermission("Ecwms:BaseData:Customer:Bank")).thenReturn(true);
        var original = bank("one", "001", "0000011111", true);
        var other = bank("two", "002", "0000011111", true);
        var next = bank("three", "001", "0000022222", false);
        when(banks.listByCustomerId("A")).thenReturn(List.of(original, other, next));
        var changes = new CustomerBankSaveParam();
        changes.setCustomerId("A");
        changes.setVersion(2L);
        var selected = new CustomerBankParam();
        selected.setCurrencyCode("001");
        selected.setCustomerBankId("three");
        selected.setVersion(0L);
        selected.setDefaulted(true);
        selected.setAccountNo(facade.doGetById("A").getBanks().getLast().getAccountNo());
        changes.setBanks(List.of(selected));
        when(banks.updateDefaultById(original, false)).thenReturn(true);
        when(banks.updateById(next)).thenReturn(true);
        facade.doBank(changes);
        assertEquals("****2222", selected.getAccountNo());
        assertEquals("0000022222", next.getAccountNo());
        assertTrue(next.getDefaulted());
        verify(banks).updateDefaultById(original, false);
        verify(banks, never()).updateDefaultById(other, false);
        selected.setAccountNo("0000033333");
        assertEquals(ResultCode.FORBIDDEN,
                assertThrows(BusinessException.class, () -> facade.doBank(changes)).getResultCode());
    }

    private CustomerBank bank(String id, String code, String number, boolean selected) {
        var account = new CustomerBank();
        account.setCustomerBankId(id);
        account.setAccountNo(number);
        account.setCurrencyCode(code);
        account.setDefaulted(selected);
        account.setVersion(0L);
        return account;
    }

    @Test
    void rejectsDuplicateDeletedIdsAndForeignDetails() {
        existing();
        when(access.hasPermission("Ecwms:BaseData:Customer:Contact")).thenReturn(true);
        var contact = new CustomerContact();
        contact.setCustomerContactId("saved");
        when(contacts.listByCustomerId("A")).thenReturn(List.of(contact));
        var param = new CustomerContactSaveParam();
        param.setCustomerId("A");
        param.setVersion(2L);
        param.setDeletedContactIds(List.of("saved", "saved"));
        assertThrows(BusinessException.class, () -> facade.doContact(param));
        verify(contacts, never()).deleteById(any());
        param.setDeletedContactIds(null);
        var foreign = new CustomerContactParam();
        foreign.setCustomerContactId("other-customer");
        param.setContacts(List.of(foreign));
        assertThrows(BusinessException.class, () -> facade.doContact(param));
        verify(contacts, never()).updateById(any());
    }
}
