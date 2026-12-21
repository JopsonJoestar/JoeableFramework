package com.joeableframework.ecwms.modules.basedata.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerContact;
import com.joeableframework.ecwms.modules.basedata.mapper.CustomerContactMapper;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerContactService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomerContactService extends CrudService<CustomerContactMapper, CustomerContact> implements ICustomerContactService {

    @Override
    public List<CustomerContact> listByCustomerId(String customerId) {
        return list(Wrappers.<CustomerContact>lambdaQuery()
                .eq(CustomerContact::getCustomerId, customerId)
                .orderByAsc(CustomerContact::getCreateTime, CustomerContact::getCustomerContactId));
    }
}
