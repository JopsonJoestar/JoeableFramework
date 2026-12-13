package com.joeableframework.admin.modules.rights.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.joeableframework.admin.modules.rights.domain.dto.param.SysUserPageQuery;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import com.joeableframework.security.principal.LoginUserDetails;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.jspecify.annotations.Nullable;

@Mapper
public interface SysUserMapper extends CrudMapper<SysUser> {

    Page<SysUser> listManageablePage(Page<SysUser> page, @Param("query") SysUserPageQuery query,
                                  @Param("loginUser") @Nullable LoginUserDetails loginUser);

    boolean existsManageableUserBySysUserId(@Param("sysUserId") String sysUserId, @Param("loginUser") LoginUserDetails loginUser);
}
