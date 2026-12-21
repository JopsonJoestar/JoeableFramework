package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRelation;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface ICustomerRelationService extends ICrudService<CustomerRelation> {

    List<CustomerRelation> listByEntrusterId(String customerId);

    boolean existsByCustomerIdAndCustomerType(String customerId, CustomerTypeEnum customerType);

    boolean existsByEntrusterId(String entrusterId);
}
