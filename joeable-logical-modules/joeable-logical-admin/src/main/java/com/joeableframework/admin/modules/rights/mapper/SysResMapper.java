package com.joeableframework.admin.modules.rights.mapper;

import com.joeableframework.admin.modules.rights.domain.dto.result.SysResRow;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

@Mapper
public interface SysResMapper extends CrudMapper<SysRes> {

    List<SysResRow> listSelfAndParentBySysResId(@Param("sysResId") String sysResId);

    Set<String> listPermissionsBySysRoleId(@Param("sysRoleId") String sysRoleId,
                                         @Param("administrator") boolean administrator,
                                         @Param("rootIds") List<String> rootIds);
}
