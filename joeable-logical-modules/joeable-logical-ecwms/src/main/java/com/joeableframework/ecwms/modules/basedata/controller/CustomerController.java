package com.joeableframework.ecwms.modules.basedata.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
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
import com.joeableframework.ecwms.modules.basedata.facade.ICustomerFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/basedata/customer")
@RequiredArgsConstructor
public class CustomerController {

    private final ICustomerFacade customerFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:BaseData:Customer:Page")
    public R<PageResult<CustomerRow>> doPageGrid(@Valid @ModelAttribute CustomerPageQuery query) {
        return R.ok(customerFacade.doPageGrid(query));
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:BaseData:Customer:GetById")
    public R<CustomerDetail> doGetById(@RequestParam("customerId") @NotBlank @Size(max = 32) String customerId) {
        return R.ok(customerFacade.doGetById(customerId));
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:BaseData:Customer:Create")
    @SysLog(value = "新增客户", module = "客户管理")
    public R<String> doCreate(@Valid @RequestBody CustomerCreateParam param) {
        return customerFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:BaseData:Customer:UpdateById")
    @SysLog(value = "修改客户", module = "客户管理")
    public R<String> doUpdateById(@Valid @RequestBody CustomerUpdateParam param) {
        return customerFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Ecwms:BaseData:Customer:Enabled")
    @SysLog(value = "启停客户", module = "客户管理")
    public R<Boolean> doEnabledById(@Valid @RequestBody CustomerEnabledParam param) {
        return customerFacade.doEnabledById(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Ecwms:BaseData:Customer:DeleteById")
    @SysLog(value = "删除客户", module = "客户管理")
    public R<Void> doDeleteById(@Valid @RequestBody CustomerDeleteParam param) {
        return customerFacade.doDeleteById(param);
    }

    @GetMapping("/account")
    @HasPermission("Ecwms:BaseData:Customer:Account")
    @SysLog(value = "查看银行账号", module = "客户管理")
    public R<String> doAccount(@RequestParam("customerBankId") @NotBlank @Size(max = 32) String customerBankId) {
        return R.ok(customerFacade.doAccount(customerBankId));
    }

    @PostMapping("/contact")
    @HasPermission("Ecwms:BaseData:Customer:Contact")
    @SysLog(value = "维护客户联系人", module = "客户管理")
    public R<String> doContact(@Valid @RequestBody CustomerContactSaveParam param) {
        return customerFacade.doContact(param);
    }

    @PostMapping("/bank")
    @HasPermission("Ecwms:BaseData:Customer:Bank")
    @SysLog(value = "维护客户银行账户", module = "客户管理")
    public R<String> doBank(@Valid @RequestBody CustomerBankSaveParam param) {
        return customerFacade.doBank(param);
    }

    @PostMapping("/relation")
    @HasPermission("Ecwms:BaseData:Customer:Relation")
    @SysLog(value = "维护客户合作关系", module = "客户管理")
    public R<String> doRelation(@Valid @RequestBody CustomerRelationSaveParam param) {
        return customerFacade.doRelation(param);
    }

    @GetMapping("/options")
    @HasPermission("Ecwms:BaseData:Customer:Options")
    public R<PageResult<BaseOption>> doOptions(@Valid @ModelAttribute BaseOptionQuery query) {
        return customerFacade.doOptions(query);
    }
}
