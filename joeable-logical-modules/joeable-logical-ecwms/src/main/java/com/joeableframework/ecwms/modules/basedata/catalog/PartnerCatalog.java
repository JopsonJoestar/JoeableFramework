package com.joeableframework.ecwms.modules.basedata.catalog;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRelation;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRole;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRelationService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRoleService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PartnerCatalog {

    private final DataAccessScope access;
    private final ICustomerService customerService;
    private final ICustomerRelationService customerRelationService;
    private final ICustomerRoleService customerRoleService;

    public PageResult<BaseOption> partners(BaseOptionQuery query) {
        if (query.getWarehouseId() == null || query.getEntrusterId() == null
                || query.getCustomerType() == null || query.getCustomerType() == CustomerTypeEnum.ENTRUSTER) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请指定仓库、委托人及合作方角色");
        }
        access.requireService(query.getWarehouseId(), query.getEntrusterId());
        query.setWarehouseId(null);
        return customerService.listServedOptions(query);
    }

    public void requirePartner(String entrusterId, String customerId, CustomerTypeEnum type) {
        if (customerId == null) {
            return;
        }
        if (!customerRelationService.exists(Wrappers.<CustomerRelation>lambdaQuery()
                .eq(CustomerRelation::getEntrusterId, entrusterId)
                .eq(CustomerRelation::getCustomerId, customerId)
                .eq(CustomerRelation::getCustomerType, type).eq(CustomerRelation::getEnabled, true))
                || !customerRoleService.exists(Wrappers.<CustomerRole>lambdaQuery()
                .eq(CustomerRole::getCustomerId, customerId).eq(CustomerRole::getCustomerType, type))
                || !customerService.exists(Wrappers.<Customer>lambdaQuery()
                .eq(Customer::getCustomerId, customerId).eq(Customer::getEnabled, true))) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择有效的" + type.getLabel() + "合作关系");
        }
    }
}
