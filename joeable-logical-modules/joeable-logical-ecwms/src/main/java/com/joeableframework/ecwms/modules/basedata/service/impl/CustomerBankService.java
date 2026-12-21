package com.joeableframework.ecwms.modules.basedata.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerBank;
import com.joeableframework.ecwms.modules.basedata.mapper.CustomerBankMapper;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerBankService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomerBankService extends CrudService<CustomerBankMapper, CustomerBank> implements ICustomerBankService {

    @Override
    public List<CustomerBank> listByCustomerId(String customerId) {
        return list(Wrappers.<CustomerBank>lambdaQuery()
                .eq(CustomerBank::getCustomerId, customerId)
                .orderByAsc(CustomerBank::getCreateTime, CustomerBank::getCustomerBankId));
    }

    @Override
    public boolean updateDefaultById(CustomerBank account, Boolean defaulted) {
        return updateFieldsById(account, fields -> fields.set(CustomerBank::getDefaulted, defaulted));
    }
}
