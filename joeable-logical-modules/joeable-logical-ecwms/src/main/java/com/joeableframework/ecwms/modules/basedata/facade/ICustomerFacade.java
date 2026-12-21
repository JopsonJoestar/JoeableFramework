package com.joeableframework.ecwms.modules.basedata.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerBankSaveParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerContactSaveParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerRelationSaveParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.CustomerDetail;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.CustomerRow;

public interface ICustomerFacade {

    PageResult<CustomerRow> doPageGrid(CustomerPageQuery query);

    CustomerDetail doGetById(String customerId);

    R<String> doCreate(CustomerCreateParam param);

    R<String> doUpdateById(CustomerUpdateParam param);

    R<Boolean> doEnabledById(CustomerEnabledParam param);

    R<Void> doDeleteById(CustomerDeleteParam param);

    String doAccount(String customerBankId);

    R<String> doContact(CustomerContactSaveParam param);

    R<String> doBank(CustomerBankSaveParam param);

    R<String> doRelation(CustomerRelationSaveParam param);

    R<PageResult<BaseOption>> doOptions(BaseOptionQuery query);
}
