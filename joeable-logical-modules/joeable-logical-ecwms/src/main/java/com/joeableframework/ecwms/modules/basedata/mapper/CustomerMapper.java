package com.joeableframework.ecwms.modules.basedata.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.CustomerPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CustomerMapper extends CrudMapper<Customer> {

    boolean existsLocinOrStockReference(@Param("customerId") String customerId);

    Page<Customer> selectCustomerPage(Page<Customer> page,
                                      @Param("query") CustomerPageQuery query,
                                      @Param("sysOrgCode") String sysOrgCode);

    Page<BaseOption> selectOptions(Page<BaseOption> page, @Param("query") BaseOptionQuery query,
                                   @Param("orgCode") String orgCode);
}
