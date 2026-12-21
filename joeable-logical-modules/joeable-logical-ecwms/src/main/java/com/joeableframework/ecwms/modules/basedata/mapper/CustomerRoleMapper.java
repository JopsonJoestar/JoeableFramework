package com.joeableframework.ecwms.modules.basedata.mapper;

import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRole;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CustomerRoleMapper extends CrudMapper<CustomerRole> {
}
