package com.joeableframework.ecwms.modules.basedata.mapper;

import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerBank;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CustomerBankMapper extends CrudMapper<CustomerBank> {
}
