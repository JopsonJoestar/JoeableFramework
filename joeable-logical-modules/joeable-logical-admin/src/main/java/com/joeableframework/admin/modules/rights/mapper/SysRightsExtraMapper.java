package com.joeableframework.admin.modules.rights.mapper;

import com.joeableframework.admin.modules.rights.domain.entity.SysRightsExtra;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Set;

@Mapper
public interface SysRightsExtraMapper extends CrudMapper<SysRightsExtra> {

    Set<String> listOrgCodesBySysRightsId(@Param("sysRightsId") String sysRightsId);
}
