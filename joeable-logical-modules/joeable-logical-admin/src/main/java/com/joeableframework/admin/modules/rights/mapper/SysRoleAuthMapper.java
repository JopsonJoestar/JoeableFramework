package com.joeableframework.admin.modules.rights.mapper;

import com.joeableframework.admin.modules.rights.domain.entity.SysRoleAuth;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SysRoleAuthMapper extends CrudMapper<SysRoleAuth> {

    boolean existsByParentRoleIdAndSysResId(@Param("parentRoleId") String parentRoleId, @Param("sysResId") String sysResId);
}
