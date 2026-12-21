package com.joeableframework.ecwms.modules.basedata.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRelation;
import com.joeableframework.ecwms.modules.basedata.mapper.CustomerRelationMapper;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRelationService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomerRelationService extends CrudService<CustomerRelationMapper, CustomerRelation> implements ICustomerRelationService {

    @Override
    public List<CustomerRelation> listByEntrusterId(String customerId) {
        return list(Wrappers.<CustomerRelation>lambdaQuery()
                .eq(CustomerRelation::getEntrusterId, customerId)
                .orderByAsc(CustomerRelation::getCreateTime, CustomerRelation::getCustomerRelationId));
    }

    @Override
    public boolean existsByCustomerIdAndCustomerType(String customerId, CustomerTypeEnum customerType) {
        return exists(Wrappers.<CustomerRelation>lambdaQuery()
                .eq(CustomerRelation::getCustomerId, customerId)
                .eq(CustomerRelation::getCustomerType, customerType));
    }

    @Override
    public boolean existsByEntrusterId(String entrusterId) {
        return exists(Wrappers.<CustomerRelation>lambdaQuery().eq(CustomerRelation::getEntrusterId, entrusterId));
    }
}
