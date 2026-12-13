package com.joeableframework.admin.modules.rights.mapper;

import com.joeableframework.admin.modules.rights.domain.dto.result.SysResMenu;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResNode;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysResRow;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;

@Mapper
public interface SysResMapper extends CrudMapper<SysRes> {

    List<SysResNode> listByRootId(@Param("rootId") String rootId);

    List<SysResRow> listSelfAndAncestorsBySysResId(@Param("sysResId") String sysResId);

    List<Integer> listDuplicateRouteNameIndexes(@Param("routeNamesJson") String routeNamesJson);

    boolean existsByRootIdAndRouteName(@Param("rootId") String rootId, @Param("routeName") String routeName,
                            @Param("excludeId") @Nullable String excludeId);

    boolean existsByPermission(@Param("permission") String permission, @Param("excludeId") @Nullable String excludeId);

    boolean existsRoleAuthBySysResId(@Param("sysResId") String sysResId);

    List<SysResMenu> listWebsiteMenusBySysRoleId(@Param("sysRoleId") String sysRoleId,
                                                @Param("administrator") boolean administrator,
                                                @Param("websiteRoot") String websiteRoot);

    Set<String> listPermissionsBySysRoleId(@Param("sysRoleId") String sysRoleId,
                                         @Param("administrator") boolean administrator,
                                         @Param("rootIds") List<String> rootIds);
}
