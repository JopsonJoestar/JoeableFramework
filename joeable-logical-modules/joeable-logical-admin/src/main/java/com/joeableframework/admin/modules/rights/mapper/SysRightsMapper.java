package com.joeableframework.admin.modules.rights.mapper;

import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import com.joeableframework.admin.modules.rights.domain.entity.SysRights;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface SysRightsMapper extends CrudMapper<SysRights> {

    boolean hasAdministratorIdentity(@Param("userId") String userId);

    List<String> lockActiveAdministratorUserIds();

    List<SysRightsDetail> listBySysUserId(@Param("sysUserId") String sysUserId);

    Optional<SysRightsDetail> getBySysUserIdAndSysRightsId(@Param("sysUserId") String sysUserId,
                                                           @Param("sysRightsId") String sysRightsId);
}
