package com.joeableframework.ecwms.modules.basedata.facade.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.catalog.StandardDataValidator;
import com.joeableframework.ecwms.modules.basedata.convert.CustomerBankConvert;
import com.joeableframework.ecwms.modules.basedata.convert.CustomerContactConvert;
import com.joeableframework.ecwms.modules.basedata.convert.CustomerConvert;
import com.joeableframework.ecwms.modules.basedata.convert.CustomerRelationConvert;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerBankParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerBankSaveParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerContactParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerContactSaveParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerRelationParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerRelationSaveParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.CustomerDetail;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.CustomerRow;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerBank;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerContact;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRelation;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRole;
import com.joeableframework.ecwms.modules.basedata.facade.ICustomerFacade;
import com.joeableframework.ecwms.modules.basedata.facade.support.BaseDataUniqueKey;
import com.joeableframework.ecwms.modules.basedata.facade.support.SensitiveFieldMasking;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerBankService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerContactService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRelationService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRoleService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IExtFieldConfigService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseEntrusterService;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import com.joeableframework.mybatisplus.service.ICrudService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CustomerFacade implements ICustomerFacade {

    private static final String CONTACT = "Ecwms:BaseData:Customer:Contact";
    private static final String BANK = "Ecwms:BaseData:Customer:Bank";
    private static final String RELATION = "Ecwms:BaseData:Customer:Relation";
    private static final String ACCOUNT = "Ecwms:BaseData:Customer:Account";

    private final ICustomerService customerService;
    private final ICustomerRoleService customerRoleService;
    private final ICustomerContactService customerContactService;
    private final ICustomerBankService customerBankService;
    private final ICustomerRelationService customerRelationService;
    private final IWarehouseEntrusterService warehouseEntrusterService;
    private final ISkuService skuService;
    private final IExtFieldConfigService extFieldConfigService;
    private final DataAccessScope dataAccessScope;
    private final StandardDataValidator standardDataValidator;
    private final AuditNameResolver auditNameResolver;
    private final CustomerConvert customerConvert;
    private final CustomerContactConvert customerContactConvert;
    private final CustomerBankConvert customerBankConvert;
    private final CustomerRelationConvert customerRelationConvert;

    @Override
    public PageResult<CustomerRow> doPageGrid(CustomerPageQuery query) {
        String org = query.getSysOrgId() == null ? null : dataAccessScope.requireOrgCode(query.getSysOrgId());
        var page = customerService.listPage(query, org);
        var ids = page.getItems().stream().map(Customer::getCustomerId).toList();
        var roles = customerRoleService.listByCustomerIds(ids).stream().collect(Collectors.groupingBy(
                CustomerRole::getCustomerId, Collectors.mapping(CustomerRole::getCustomerType, Collectors.toList())));
        var rows = page.getItems().stream().map(customer -> {
            CustomerRow row = customerConvert.toRow(customer);
            row.setCustomerTypes(roles.getOrDefault(row.getCustomerId(), List.of()));
            return row;
        }).toList();
        auditNameResolver.fillAudit(rows);
        return new PageResult<>(rows, page.getTotal());
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerDetail doGetById(String customerId) {
        var customer = visibleCustomer(customerId);
        CustomerDetail detail = customerConvert.toDetail(customer);
        detail.setSysOrgId(dataAccessScope.getOrgId(customer.getSysOrgCode()));
        detail.setCustomerTypes(customerRoleService.listByCustomerIds(List.of(customerId))
                .stream().map(CustomerRole::getCustomerType).toList());
        if (dataAccessScope.hasPermission(CONTACT)) {
            detail.setContacts(customerContactService.listByCustomerId(customerId)
                    .stream().map(customerContactConvert::toRow).toList());
        }
        if (dataAccessScope.hasPermission(BANK)) {
            detail.setBanks(customerBankService.listByCustomerId(customerId).stream().map(account -> {
                var row = customerBankConvert.toRow(account);
                row.setAccountNo(SensitiveFieldMasking.mask(account.getAccountNo()));
                return row;
            }).toList());
        }
        if (dataAccessScope.hasPermission(RELATION)) {
            detail.setRelations(customerRelationService.listByEntrusterId(customerId).stream().map(relation -> {
                var row = customerRelationConvert.toRow(relation);
                row.setOwn(customer.getCustomerId().equals(relation.getCustomerId()));
                return row;
            }).toList());
        }
        auditNameResolver.fillAudit(List.of(detail));
        return detail;
    }

    private Customer visibleCustomer(String id) {
        var customer = customerService.getOptById(id)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        dataAccessScope.requireVisible(customer.getSysOrgCode(), customer.getCreateId());
        return customer;
    }

    @Override
    public String doAccount(String customerBankId) {
        if (!dataAccessScope.hasPermission(BANK) || !dataAccessScope.hasPermission("Ecwms:BaseData:Customer:GetById")) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        var bank = customerBankService.getOptById(customerBankId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        visibleCustomer(bank.getCustomerId());
        return bank.getAccountNo();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doCreate(CustomerCreateParam param) {
        Customer customer = customerConvert.toEntity(param);
        customer.setSysOrgCode(dataAccessScope.requireOrgCode(param.getSysOrgId()));
        standardDataValidator.requireCountry(customer.getCountryCode());
        validateParent(customer);
        if (customerService.existsByCustomerCode(customer.getCustomerCode())) {
            throw new BusinessException(ResultCode.DUPLICATE_RECORD, "客户编码已存在");
        }
        if (!BaseDataUniqueKey.unique(customer, customerService::save)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        String id = customer.getCustomerId();
        saveRoles(id, param.getCustomerTypes(), List.of());
        saveContacts(id, param.getContacts(), null);
        saveBanks(id, param.getBanks(), null);
        saveRelations(id, param.getRelations(), null);
        return R.ok(id);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doUpdateById(CustomerUpdateParam param) {
        Customer customer = requireCustomer(param.getCustomerId(), param.getVersion());
        String id = customer.getCustomerId();
        String org = dataAccessScope.requireOrgCode(param.getSysOrgId());
        if (!customer.getCustomerCode().equals(param.getCustomerCode())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "客户编码不可修改");
        }
        if (!org.equals(customer.getSysOrgCode()) && (skuService.existsByEntrusterId(id)
                || extFieldConfigService.existsByEntrusterId(id) || warehouseEntrusterService.existsByEntrusterId(id))) {
            throw new BusinessException(ResultCode.RELATED_DATA_EXISTS, "客户已有商品、扩展配置或服务仓库，无法变更组织");
        }
        String previousParent = customer.getParentCustomerId();
        String previousCountry = customer.getCountryCode();
        customerConvert.toEntity(param, customer);
        customer.setSysOrgCode(org);
        if (!Objects.equals(previousParent, customer.getParentCustomerId())) {
            validateParent(customer);
        }
        if (!Objects.equals(previousCountry, customer.getCountryCode())) {
            standardDataValidator.requireCountry(customer.getCountryCode());
        }
        if (!customerService.updateById(customer)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        saveRoles(id, param.getCustomerTypes(), customerRoleService.listByCustomerIds(List.of(id)));
        saveContacts(id, param.getContacts(), param.getDeletedContactIds());
        saveBanks(id, param.getBanks(), param.getDeletedBankIds());
        saveRelations(id, param.getRelations(), param.getDeletedRelationIds());
        return R.ok(id);
    }

    private void validateParent(Customer customer) {
        String parentId = customer.getParentCustomerId();
        Set<String> visited = new HashSet<>();
        visited.add(customer.getCustomerId());
        while (parentId != null) {
            var parent = customerService.getByIdForUpdate(parentId)
                    .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "上级客户不存在"));
            if (!visited.add(parent.getCustomerId())) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "客户不能与自身形成循环隶属关系");
            }
            if (parentId.equals(customer.getParentCustomerId())) {
                dataAccessScope.requireVisible(parent.getSysOrgCode(), parent.getCreateId());
                if (!Boolean.TRUE.equals(parent.getEnabled())) {
                    throw new BusinessException(ResultCode.RESOURCE_DISABLED, "上级客户已停用");
                }
                customer.setParentCustomerId(parent.getCustomerId());
            }
            parentId = parent.getParentCustomerId();
        }
    }

    private void saveRoles(String customerId, List<CustomerTypeEnum> roles, List<CustomerRole> existing) {
        Set<CustomerTypeEnum> additions = EnumSet.copyOf(roles);
        if (additions.size() != roles.size()) {
            throw new BusinessException(ResultCode.DUPLICATE_RECORD, "客户角色重复");
        }
        for (CustomerRole role : existing) {
            if (additions.remove(role.getCustomerType())) {
                continue;
            }
            requireUnusedRole(customerId, role.getCustomerType());
            if (!customerRoleService.deleteById(role.getCustomerRoleId())) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
        for (var type : additions) {
            CustomerRole role = new CustomerRole();
            role.setCustomerId(customerId);
            role.setCustomerType(type);
            if (!BaseDataUniqueKey.unique(role, customerRoleService::save)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
            }
        }
    }

    private void requireUnusedRole(String customerId, CustomerTypeEnum type) {
        boolean used = type == CustomerTypeEnum.ENTRUSTER
                ? warehouseEntrusterService.existsByEntrusterId(customerId) || skuService.existsByEntrusterId(customerId)
                    || extFieldConfigService.existsByEntrusterId(customerId) || customerRelationService.existsByEntrusterId(customerId)
                : customerRelationService.existsByCustomerIdAndCustomerType(customerId, type);
        if (used) {
            throw new BusinessException(ResultCode.RELATED_DATA_EXISTS, type.getLabel() + "角色已被使用，请先解除关联");
        }
    }

    // 所有子资料维护先锁定主档并校验版本，按客户串行切换默认账户和更新从表。
    private Customer requireCustomer(String id, Long version) {
        var customer = customerService.getByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        dataAccessScope.requireVisible(customer.getSysOrgCode(), customer.getCreateId());
        if (!Objects.equals(version, customer.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return customer;
    }

    @Override
    @Transactional
    public R<Boolean> doEnabledById(CustomerEnabledParam param) {
        Customer customer = requireCustomer(param.getCustomerId(), param.getVersion());
        if (!customerService.updateEnabledById(customer, param.getEnabled())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(param.getEnabled());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doDeleteById(CustomerDeleteParam param) {
        String id = requireCustomer(param.getCustomerId(), param.getVersion()).getCustomerId();
        if (customerService.existsLocinOrStockReference(id)) {
            throw new BusinessException(ResultCode.RELATED_DATA_EXISTS, "客户已被入库或库存引用");
        }
        if (customerService.existsByParentCustomerId(id)) {
            throw new BusinessException(ResultCode.RELATED_DATA_EXISTS, "客户存在下级客户，无法删除");
        }
        var roles = customerRoleService.listByCustomerIds(List.of(id));
        roles.forEach(role -> requireUnusedRole(id, role.getCustomerType()));
        var contacts = customerContactService.listByCustomerId(id);
        var banks = customerBankService.listByCustomerId(id);
        if (!contacts.isEmpty() && !dataAccessScope.hasPermission(CONTACT)
                || !banks.isEmpty() && !dataAccessScope.hasPermission(BANK)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "删除客户需要其关联子资料的维护权限");
        }
        deleteRows(customerContactService, contacts.stream().map(CustomerContact::getCustomerContactId).toList());
        deleteRows(customerBankService, banks.stream().map(CustomerBank::getCustomerBankId).toList());
        deleteRows(customerRoleService, roles.stream().map(CustomerRole::getCustomerRoleId).toList());
        if (!customerService.deleteById(id)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doContact(CustomerContactSaveParam param) {
        var customer = requireCustomer(param.getCustomerId(), param.getVersion());
        saveContacts(customer.getCustomerId(), param.getContacts(), param.getDeletedContactIds());
        if (!customerService.updateById(customer)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(customer.getCustomerId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doBank(CustomerBankSaveParam param) {
        var customer = requireCustomer(param.getCustomerId(), param.getVersion());
        saveBanks(customer.getCustomerId(), param.getBanks(), param.getDeletedBankIds());
        if (!customerService.updateById(customer)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(customer.getCustomerId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doRelation(CustomerRelationSaveParam param) {
        var customer = requireCustomer(param.getCustomerId(), param.getVersion());
        saveRelations(customer.getCustomerId(), param.getRelations(), param.getDeletedRelationIds());
        if (!customerService.updateById(customer)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(customer.getCustomerId());
    }

    private void saveContacts(String id, List<CustomerContactParam> contacts, List<String> deleted) {
        if (CollUtil.isEmpty(contacts) && CollUtil.isEmpty(deleted)) {
            return;
        }
        if (!dataAccessScope.hasPermission(CONTACT)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        var existing = removeDeleted(customerContactService, customerContactService.listByCustomerId(id),
                CustomerContact::getCustomerContactId, deleted);
        for (var param : CollUtil.emptyIfNull(contacts)) {
            CustomerContact contact;
            if (param.getCustomerContactId() == null) {
                contact = customerContactConvert.toEntity(param);
                contact.setCustomerId(id);
            } else {
                contact = takeRow(existing, param.getCustomerContactId(), param.getVersion());
                customerContactConvert.toEntity(param, contact);
            }
            persistDetail(customerContactService, contact, contact.getCustomerContactId());
        }
    }

    private void saveBanks(String id, List<CustomerBankParam> banks, List<String> deleted) {
        if (CollUtil.isEmpty(banks) && CollUtil.isEmpty(deleted)) {
            return;
        }
        if (!dataAccessScope.hasPermission(BANK)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        var existing = removeDeleted(customerBankService, customerBankService.listByCustomerId(id),
                CustomerBank::getCustomerBankId, deleted);
        var changes = new ArrayList<CustomerBank>();
        Set<String> defaults = new HashSet<>();
        Set<List<String>> keys = new HashSet<>();
        for (var param : CollUtil.emptyIfNull(banks)) {
            CustomerBank bank;
            if (param.getCustomerBankId() == null) {
                bank = customerBankConvert.toEntity(param);
                bank.setCustomerId(id);
                standardDataValidator.requireCurrency(bank.getCurrencyCode());
            } else {
                bank = takeRow(existing, param.getCustomerBankId(), param.getVersion());
                if (!Objects.equals(bank.getCurrencyCode(), param.getCurrencyCode())) {
                    standardDataValidator.requireCurrency(param.getCurrencyCode());
                }
                customerBankConvert.toEntity(param, bank);
                bank.setAccountNo(SensitiveFieldMasking.merge(bank.getAccountNo(), param.getAccountNo(),
                        dataAccessScope.hasPermission(ACCOUNT)));
            }
            if (StrUtil.isBlank(bank.getAccountNo()) || bank.getAccountNo().contains("*")) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请录入完整银行账号");
            }
            if (!bank.getEnabled()) {
                bank.setDefaulted(false);
            }
            if (bank.getDefaulted() && !defaults.add(bank.getCurrencyCode())) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "每个币别只能有一个有效默认账户");
            }
            if (!keys.add(List.of(bank.getCurrencyCode(), bank.getAccountNo()))) {
                throw new BusinessException(ResultCode.DUPLICATE_RECORD, "同币别银行账号重复");
            }
            changes.add(bank);
        }
        for (CustomerBank previous : existing.values()) {
            if (keys.contains(List.of(previous.getCurrencyCode(), previous.getAccountNo()))) {
                throw new BusinessException(ResultCode.DUPLICATE_RECORD, "同币别银行账号重复");
            }
            if (Boolean.TRUE.equals(previous.getDefaulted()) && defaults.contains(previous.getCurrencyCode())
                    && !customerBankService.updateDefaultById(previous, false)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
        for (var account : changes) {
            persistDetail(customerBankService, account, account.getCustomerBankId());
        }
    }

    private void saveRelations(String id, List<CustomerRelationParam> relations, List<String> deleted) {
        if (CollUtil.isEmpty(relations) && CollUtil.isEmpty(deleted)) {
            return;
        }
        if (!dataAccessScope.hasPermission(RELATION)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (!customerRoleService.existsByCustomerIdAndCustomerType(id, CustomerTypeEnum.ENTRUSTER)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "仅委托人可维护合作关系");
        }
        var existing = removeDeleted(customerRelationService, customerRelationService.listByEntrusterId(id),
                CustomerRelation::getCustomerRelationId, deleted);
        var changes = new ArrayList<CustomerRelation>();
        Set<List<String>> keys = new HashSet<>();
        for (var param : CollUtil.emptyIfNull(relations)) {
            CustomerRelation relation;
            if (param.getCustomerRelationId() == null) {
                relation = customerRelationConvert.toEntity(param);
                relation.setEntrusterId(id);
            } else {
                relation = takeRow(existing, param.getCustomerRelationId(), param.getVersion());
                customerRelationConvert.toEntity(param, relation);
            }
            var type = relation.getCustomerType();
            String target = Boolean.TRUE.equals(param.getOwn()) ? id : relation.getCustomerId();
            if (StrUtil.isBlank(target) || type == CustomerTypeEnum.ENTRUSTER) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择合作方和有效合作角色");
            }
            if (id.equalsIgnoreCase(target)) {
                if (type != CustomerTypeEnum.SHIPPER) {
                    throw new BusinessException(ResultCode.INVALID_ARGUMENT, "与自身关联仅支持自有货权");
                }
                relation.setCustomerId(id);
            } else {
                var partner = customerService.getByIdForUpdate(target)
                        .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "合作方不存在"));
                dataAccessScope.requireVisible(partner.getSysOrgCode(), partner.getCreateId());
                if (relation.getEnabled() && !Boolean.TRUE.equals(partner.getEnabled())) {
                    throw new BusinessException(ResultCode.RESOURCE_DISABLED, "合作方已停用");
                }
                relation.setCustomerId(partner.getCustomerId());
            }
            if (!customerRoleService.existsByCustomerIdAndCustomerType(relation.getCustomerId(), type)) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "合作方缺少对应客户角色");
            }
            if (!keys.add(List.of(relation.getCustomerId(), type.getCode()))) {
                throw new BusinessException(ResultCode.DUPLICATE_RECORD, "合作关系重复");
            }
            changes.add(relation);
        }
        for (var previous : existing.values()) {
            if (keys.contains(List.of(previous.getCustomerId(), previous.getCustomerType().getCode()))) {
                throw new BusinessException(ResultCode.DUPLICATE_RECORD, "合作关系重复");
            }
        }
        for (var relation : changes) {
            persistDetail(customerRelationService, relation, relation.getCustomerRelationId());
        }
    }

    private static <T extends CrudEntity> void persistDetail(ICrudService<T> service, T row, String id) {
        if (id == null) {
            if (!BaseDataUniqueKey.unique(row, service::save)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
            }
        } else if (!BaseDataUniqueKey.unique(row, service::updateById)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    private static <T extends CrudEntity> Map<String, T> removeDeleted(ICrudService<T> service, List<T> rows,
                                                                       Function<T, String> key, List<String> deleted) {
        var remaining = rows.stream().collect(Collectors.toMap(key, Function.identity()));
        for (String id : CollUtil.emptyIfNull(deleted)) {
            if (remaining.remove(id) == null) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "删除明细不属于当前客户或主键重复");
            }
        }
        deleteRows(service, deleted);
        return remaining;
    }

    private static void deleteRows(ICrudService<?> service, List<String> deleted) {
        for (String id : CollUtil.emptyIfNull(deleted)) {
            if (!service.deleteById(id)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
    }

    // 从当前客户所属明细中逐条移出，重复主键、跨客户主键、同时更新和删除都会被拒绝。
    private static <T extends CrudEntity> T takeRow(Map<String, T> rows, String id, Long version) {
        T row = rows.remove(id);
        if (row == null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "明细不属于当前客户或主键重复");
        }
        if (!Objects.equals(row.getVersion(), version)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return row;
    }

    @Override
    public R<PageResult<BaseOption>> doOptions(BaseOptionQuery query) {
        if (query.getWarehouseId() != null) {
            dataAccessScope.requireWarehouse(query.getWarehouseId());
            return R.ok(customerService.listServedOptions(query));
        }
        if (query.getEntrusterId() != null) {
            dataAccessScope.requireEntruster(query.getEntrusterId());
        }
        String code = query.getSysOrgId() == null ? null : dataAccessScope.requireOrgCode(query.getSysOrgId());
        return R.ok(customerService.listOptions(query, code));
    }
}
