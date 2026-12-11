package com.joeableframework.admin.modules.rights.mapper;

import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysUserMapper extends CrudMapper<SysUser> {
}
