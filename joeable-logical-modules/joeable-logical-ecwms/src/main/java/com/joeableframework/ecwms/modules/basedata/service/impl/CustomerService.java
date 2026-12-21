package com.joeableframework.ecwms.modules.basedata.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.mapper.CustomerMapper;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Service
public class CustomerService extends CrudService<CustomerMapper, Customer> implements ICustomerService {

    @Override
    public boolean existsLocinOrStockReference(String customerId) {
        return getBaseMapper().existsLocinOrStockReference(customerId);
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<Customer> listPage(CustomerPageQuery query, String sysOrgCode) {
        Page<Customer> page = Page.of(query.getPage(), query.getPageSize());
        getBaseMapper().selectCustomerPage(page, query, sysOrgCode);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    public Optional<Customer> getByIdForUpdate(String customerId) {
        return getOneOpt(Wrappers.<Customer>lambdaQuery()
                .eq(Customer::getCustomerId, customerId)
                .last("FOR UPDATE"));
    }

    @Override
    public List<Customer> listIdentitiesByIds(Collection<String> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return list(Wrappers.<Customer>lambdaQuery()
                .select(Customer::getCustomerId, Customer::getCustomerCode, Customer::getCustomerName,
                        Customer::getSysOrgCode, Customer::getCreateId)
                .in(Customer::getCustomerId, ids));
    }

    @Override
    public boolean existsByParentCustomerId(String customerId) {
        return exists(Wrappers.<Customer>lambdaQuery().eq(Customer::getParentCustomerId, customerId));
    }

    @Override
    public boolean existsByCustomerCode(String customerCode) {
        return exists(Wrappers.<Customer>lambdaQuery().eq(Customer::getCustomerCode, customerCode));
    }

    @Override
    public boolean updateEnabledById(Customer customer, Boolean enabled) {
        return updateFieldsById(customer, fields -> fields.set(Customer::getEnabled, enabled));
    }

    @Override
    @DataScope(selfWithinOrg = true)
    public PageResult<BaseOption> listOptions(BaseOptionQuery query, String orgCode) {
        var page = getBaseMapper().selectOptions(Page.of(query.getPage(), query.getPageSize()), query, orgCode);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    public PageResult<BaseOption> listServedOptions(BaseOptionQuery query) {
        var page = getBaseMapper().selectOptions(Page.of(query.getPage(), query.getPageSize()), query, null);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }
}
