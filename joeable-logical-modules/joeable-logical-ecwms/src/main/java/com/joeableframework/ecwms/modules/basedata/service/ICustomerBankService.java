package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerBank;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface ICustomerBankService extends ICrudService<CustomerBank> {

    List<CustomerBank> listByCustomerId(String customerId);

    boolean updateDefaultById(CustomerBank account, Boolean defaulted);
}
