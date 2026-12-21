package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRole;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface ICustomerRoleService extends ICrudService<CustomerRole> {

    List<CustomerRole> listByCustomerIds(List<String> customerIds);

    boolean existsByCustomerIdAndCustomerType(String customerId, CustomerTypeEnum customerType);
}
