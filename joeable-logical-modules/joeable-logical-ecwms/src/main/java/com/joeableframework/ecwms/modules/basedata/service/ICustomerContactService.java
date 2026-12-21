package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerContact;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface ICustomerContactService extends ICrudService<CustomerContact> {

    List<CustomerContact> listByCustomerId(String customerId);
}
