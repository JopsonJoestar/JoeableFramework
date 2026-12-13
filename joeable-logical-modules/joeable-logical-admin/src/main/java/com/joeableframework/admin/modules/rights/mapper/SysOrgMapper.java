package com.joeableframework.admin.modules.rights.mapper;

import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.jspecify.annotations.Nullable;

@Mapper
public interface SysOrgMapper extends CrudMapper<SysOrg> {

    @Nullable String getMaxSysOrgCodeByParentId(@Param("parentId") @Nullable String parentId);
}
