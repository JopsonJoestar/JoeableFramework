package com.joeableframework.ecwms.modules.basedata.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRole;
import com.joeableframework.ecwms.modules.basedata.mapper.CustomerRoleMapper;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRoleService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomerRoleService extends CrudService<CustomerRoleMapper, CustomerRole> implements ICustomerRoleService {

    @Override
    public List<CustomerRole> listByCustomerIds(List<String> customerIds) {
        if (customerIds.isEmpty()) {
            return List.of();
        }
        return list(Wrappers.<CustomerRole>lambdaQuery()
                .in(CustomerRole::getCustomerId, customerIds)
                .orderByAsc(CustomerRole::getCreateTime, CustomerRole::getCustomerRoleId));
    }

    @Override
    public boolean existsByCustomerIdAndCustomerType(String customerId, CustomerTypeEnum customerType) {
        return exists(Wrappers.<CustomerRole>lambdaQuery()
                .eq(CustomerRole::getCustomerId, customerId)
                .eq(CustomerRole::getCustomerType, customerType));
    }
}
