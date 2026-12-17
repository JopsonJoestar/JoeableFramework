package com.joeableframework.admin.modules.rights.mapper;

import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.jspecify.annotations.Nullable;

@Mapper
public interface SysRoleMapper extends CrudMapper<SysRole> {

    @Nullable String getMaxSysRoleCodeByParentId(@Param("parentId") String parentId);
}
