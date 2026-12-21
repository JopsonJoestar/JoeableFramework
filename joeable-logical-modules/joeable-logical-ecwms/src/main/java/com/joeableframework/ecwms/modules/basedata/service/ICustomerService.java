package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ICustomerService extends ICrudService<Customer> {

    boolean existsLocinOrStockReference(String customerId);

    PageResult<Customer> listPage(CustomerPageQuery query, String sysOrgCode);

    Optional<Customer> getByIdForUpdate(String customerId);

    List<Customer> listIdentitiesByIds(Collection<String> ids);

    boolean existsByParentCustomerId(String customerId);

    boolean existsByCustomerCode(String customerCode);

    boolean updateEnabledById(Customer customer, Boolean enabled);

    PageResult<BaseOption> listOptions(BaseOptionQuery query, String orgCode);

    PageResult<BaseOption> listServedOptions(BaseOptionQuery query);
}
