package com.joeableframework.admin.rights;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableFieldInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.joeableframework.admin.modules.rights.convert.SysResConvert;
import com.joeableframework.admin.modules.rights.domain.entity.SysOrg;
import com.joeableframework.admin.modules.rights.domain.entity.SysRes;
import com.joeableframework.admin.modules.rights.domain.entity.SysRights;
import com.joeableframework.admin.modules.rights.domain.entity.SysRightsExtra;
import com.joeableframework.admin.modules.rights.domain.entity.SysRole;
import com.joeableframework.admin.modules.rights.domain.entity.SysRoleAuth;
import com.joeableframework.admin.modules.rights.mapper.SysOrgMapper;
import com.joeableframework.admin.modules.rights.mapper.SysResMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRightsExtraMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRightsMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRoleAuthMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRoleMapper;
import com.joeableframework.admin.modules.rights.service.impl.SysOrgService;
import com.joeableframework.admin.modules.rights.service.impl.SysResService;
import com.joeableframework.admin.modules.rights.service.impl.SysRightsExtraService;
import com.joeableframework.admin.modules.rights.service.impl.SysRightsService;
import com.joeableframework.admin.modules.rights.service.impl.SysRoleAuthService;
import com.joeableframework.admin.modules.rights.service.impl.SysRoleService;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SysRightsMapperTest {

    @Test
    void assignmentOptionsKeepTreeScopeAndOrderButExcludeRemarksAndAuditFields() {
        var configuration = new MybatisConfiguration();
        configuration.addMapper(SysOrgMapper.class);
        configuration.addMapper(SysRoleMapper.class);
        var orgs = new SysOrgService();
        var roles = new SysRoleService();
        var orgMapper = mock(SysOrgMapper.class);
        var roleMapper = mock(SysRoleMapper.class);
        ReflectionTestUtils.setField(orgs, "baseMapper", orgMapper);
        ReflectionTestUtils.setField(roles, "baseMapper", roleMapper);
        var queries = new ArrayList<LambdaQueryWrapper<?>>();
        when(orgMapper.selectList(any())).thenAnswer(call -> {
            queries.add(call.getArgument(0));
            return List.of();
        });
        when(roleMapper.selectList(any())).thenAnswer(call -> {
            queries.add(call.getArgument(0));
            return List.of();
        });
        orgs.listAssignmentOptions("001");
        orgs.listOrdered("001");
        roles.listAssignmentOptions("001001");
        roles.listOrdered("001001");

        assertThat(queries.get(0).getSqlSelect()).isEqualTo(
                "sys_org_id,parent_id,sys_org_code,sys_org_name,sys_org_type,sort_no,enabled");
        assertThat(queries.get(2).getSqlSelect()).isEqualTo(
                "sys_role_id,parent_id,sys_role_code,sys_role_name,sort_no,enabled");
        for (int index : List.of(0, 2)) {
            var options = queries.get(index);
            var management = queries.get(index + 1);
            assertThat(management.getSqlSelect()).isNull();
            assertThat(options.getSqlSegment()).isEqualTo(management.getSqlSegment())
                    .contains("LIKE", "ORDER BY sort_no").doesNotContain("enabled");
            assertThat(options.getParamNameValuePairs()).isEqualTo(management.getParamNameValuePairs());
        }
    }

    @Test
    void projectsOnlyGrantedResourceIdsAndChecksDependenciesWithoutJoiningTheResourceTable() {
        var configuration = new MybatisConfiguration();
        configuration.addMapper(SysRoleAuthMapper.class);
        var mapper = mock(SysRoleAuthMapper.class);
        var service = new SysRoleAuthService();
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        when(mapper.selectList(any())).thenAnswer(call -> {
            LambdaQueryWrapper<SysRoleAuth> query = call.getArgument(0);
            var sql = configuration.getMappedStatement(SysRoleAuthMapper.class.getName() + ".selectList")
                    .getBoundSql(Map.of(Constants.WRAPPER, query)).getSql();
            assertThat(sql).containsPattern("SELECT\\s+sys_role_auth_id,\\s*sys_res_id\\s+FROM sys_role_auth")
                    .contains("sys_role_id = ?").containsPattern("deleted\\s*=\\s*0");
            assertThat(query.getParamNameValuePairs().values()).containsExactly("role");
            return List.of();
        });
        assertThat(service.listBySysRoleId("role")).isEmpty();
        when(mapper.selectObjs(any())).thenAnswer(call -> {
            LambdaQueryWrapper<SysRoleAuth> query = call.getArgument(0);
            var sql = configuration.getMappedStatement(SysRoleAuthMapper.class.getName() + ".selectObjs")
                    .getBoundSql(Map.of(Constants.WRAPPER, query)).getSql().replaceAll("\\s+", " ");
            assertThat(sql).contains("SELECT sys_res_id FROM sys_role_auth", "sys_role_id = ?", "sys_res_id IS NOT NULL")
                    .containsPattern("deleted\\s*=\\s*0").doesNotContainIgnoringCase("JOIN");
            assertThat(query.getParamNameValuePairs().values()).containsExactly("role");
            return List.of("MenuId", "menuID");
        });
        var ids = service.listSysResIdsBySysRoleId("role");
        assertThat(ids).containsExactly("MenuId");
        assertThat(ids.contains("MENUID")).isTrue();
        when(mapper.exists(any())).thenAnswer(call -> {
            LambdaQueryWrapper<SysRoleAuth> query = call.getArgument(0);
            var sql = configuration.getMappedStatement(SysRoleAuthMapper.class.getName() + ".selectCount")
                    .getBoundSql(Map.of(Constants.WRAPPER, query)).getSql();
            assertThat(sql).contains("sys_role_auth", "sys_res_id = ?")
                    .containsPattern("deleted\\s*=\\s*0").doesNotContainIgnoringCase("JOIN");
            assertThat(query.getParamNameValuePairs().values()).containsExactly("menu");
            return true;
        });
        assertThat(service.existsBySysResId("menu")).isTrue();
    }

    @Test
    void scopesFlatTreeAndMenuReadsToOneApplicationAndKeepsTheApplicationImmutable() {
        var configuration = new MybatisConfiguration();
        configuration.addMapper(SysResMapper.class);
        var mapper = mock(SysResMapper.class);
        var service = new SysResService(mock(SysResConvert.class));
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        var reads = new ArrayList<String>();
        when(mapper.selectList(any())).thenAnswer(call -> {
            LambdaQueryWrapper<SysRes> query = call.getArgument(0);
            var sql = configuration.getMappedStatement(SysResMapper.class.getName() + ".selectList")
                    .getBoundSql(Map.of(Constants.WRAPPER, query)).getSql().replaceAll("\\s+", " ");
            assertThat(sql).contains(" FROM sys_res ", "sys_app_id = ?")
                    .containsPattern("deleted\\s*=\\s*0").containsPattern("ORDER BY sort_no ASC,\\s*sys_res_id ASC")
                    .doesNotContain("JOIN", "RECURSIVE");
            assertThat(query.getParamNameValuePairs().values()).contains("app");
            reads.add(sql);
            return List.of();
        });
        service.listByRootId("app");
        service.listMenusByRootId("app", true, Set.of());
        assertThat(reads).hasSize(2);
        assertThat(reads.getFirst()).contains("remark", "route_meta", "component", "update_time").doesNotContain("enabled = ?");
        assertThat(reads.getLast()).contains("enabled = ?", "sys_res_type IN").doesNotContain("remark", "permission");
        var resource = new SysRes();
        resource.setSysAppId("app");
        resource.setParentId("new-parent");
        var update = configuration.getMappedStatement(SysResMapper.class.getName() + ".updateById")
                .getBoundSql(Map.of(Constants.ENTITY, resource)).getSql();
        assertThat(update).contains("parent_id").doesNotContain("sys_app_id");
    }

    @Test
    void routeLookupUsesTheOriginalNameInOneAppAndExcludesOnlyTheEditedId() {
        var configuration = new MybatisConfiguration();
        configuration.addMapper(SysResMapper.class);
        var mapper = mock(SysResMapper.class);
        var service = new SysResService(mock(SysResConvert.class));
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        when(mapper.exists(any())).thenAnswer(call -> {
            LambdaQueryWrapper<SysRes> query = call.getArgument(0);
            var sql = configuration.getMappedStatement(SysResMapper.class.getName() + ".selectCount")
                    .getBoundSql(Map.of(Constants.WRAPPER, query)).getSql();
            assertThat(sql).contains("sys_app_id = ?", "route_name = ?")
                    .containsPattern("deleted\\s*=\\s*0").doesNotContain("enabled", "parent_id", "RECURSIVE");
            if (sql.contains("sys_res_id <> ?")) {
                assertThat(query.getParamNameValuePairs().values()).containsExactlyInAnyOrder("app", "Café", "current");
                return false;
            }
            assertThat(query.getParamNameValuePairs().values()).containsExactlyInAnyOrder("app", "Café");
            return true;
        });
        assertThat(service.existsByRootIdAndRouteName("app", "Café", null)).isTrue();
        assertThat(service.existsByRootIdAndRouteName("app", "Café", "current")).isFalse();
    }

    @Test
    void permissionBatchesCoverAllTreesAndIncludeDisabledResources() {
        var configuration = new MybatisConfiguration();
        configuration.addMapper(SysResMapper.class);
        var mapper = mock(SysResMapper.class);
        var service = new SysResService(mock(SysResConvert.class));
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        var sizes = new ArrayList<Integer>();
        when(mapper.selectObjs(any())).thenAnswer(call -> {
            LambdaQueryWrapper<SysRes> query = call.getArgument(0);
            var sql = configuration.getMappedStatement(SysResMapper.class.getName() + ".selectObjs")
                    .getBoundSql(Map.of(Constants.WRAPPER, query)).getSql().replaceAll("\\s+", " ");
            assertThat(sql).contains("SELECT permission FROM sys_res", "permission IN")
                    .containsPattern("deleted\\s*=\\s*0").doesNotContain("enabled", "parent_id");
            sizes.add(query.getParamNameValuePairs().size());
            return List.of("Admin:Qa:Menu:Read0");
        });
        assertThat(service.listExistingPermissions(Set.of())).isEmpty();
        var permissions = IntStream.range(0, 1000).mapToObj(i -> "Admin:Qa:Menu:Read" + i).collect(Collectors.toSet());
        assertThat(service.listExistingPermissions(permissions).contains("Admin:QA:Menu:Read0")).isTrue();
        assertThat(sizes).containsExactly(1000);
        permissions.add("Admin:Qa:Menu:Read1000");
        service.listExistingPermissions(permissions);
        assertThat(sizes).containsExactly(1000, 1000, 1);
    }

    @Test
    void roleAllocationReadsHistoryButOnlyLiveCodesOccupyGaps() {
        var configuration = new MybatisConfiguration();
        String xml = "mapper/rights/SysRoleMapper.xml";
        new XMLMapperBuilder(SysRoleMapper.class.getClassLoader().getResourceAsStream(xml), configuration,
                xml, configuration.getSqlFragments()).parse();
        var statement = configuration.getMappedStatement(SysRoleMapper.class.getName() + ".getMaxSysRoleCodeByParentId");
        assertThat(statement.getBoundSql(Map.of("parentId", "Role")).getSql())
                .contains("MAX(sys_role_code)", "parent_id = ?").doesNotContain("deleted", "enabled");
        var mapper = mock(SysRoleMapper.class);
        var service = new SysRoleService();
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        when(mapper.selectObjs(any())).thenAnswer(call -> {
            LambdaQueryWrapper<SysRole> query = call.getArgument(0);
            var sql = configuration.getMappedStatement(SysRoleMapper.class.getName() + ".selectObjs")
                    .getBoundSql(Map.of(Constants.WRAPPER, query)).getSql().replaceAll("\\s+", " ");
            assertThat(sql).contains("SELECT sys_role_code FROM sys_role", "parent_id = ?")
                    .containsPattern("deleted\\s*=\\s*0").doesNotContain("enabled");
            assertThat(query.getParamNameValuePairs().values()).containsExactly("Role");
            return List.of("001001");
        });
        assertThat(service.listActiveCodesByParentId("Role")).containsExactly("001001");
        var role = new SysRole();
        role.setSysRoleId("id");
        role.setParentId("parent");
        role.setSysRoleCode("001001");
        role.setSysRoleName("changed");
        var update = configuration.getMappedStatement(SysRoleMapper.class.getName() + ".updateById")
                .getBoundSql(Map.of(Constants.ENTITY, role)).getSql();
        assertThat(update).contains("sys_role_name").doesNotContain("parent_id", "sys_role_code");
    }

    @Test
    void checksOnlyDirectChildrenUsingOneGrantQueryPerThousandResources() {
        var configuration = new MybatisConfiguration();
        configuration.addMapper(SysRoleAuthMapper.class);
        var mapper = mock(SysRoleAuthMapper.class);
        var service = new SysRoleAuthService();
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        when(mapper.exists(any())).thenAnswer(call -> {
            LambdaQueryWrapper<SysRoleAuth> query = call.getArgument(0);
            var sql = configuration.getMappedStatement(SysRoleAuthMapper.class.getName() + ".selectCount")
                    .getBoundSql(Map.of(Constants.WRAPPER, query)).getSql().replaceAll("\\s+", " ");
            assertThat(sql).contains("FROM sys_role_auth", "sys_role_code LIKE ?", "CHAR_LENGTH(sys_role_code) = ?",
                            "sys_res_id IN").containsPattern("deleted\\s*=\\s*0").doesNotContainIgnoringCase("JOIN");
            var values = query.getParamNameValuePairs().values();
            assertThat(values).contains("001002%", 9).hasSizeLessThanOrEqualTo(1002);
            return values.contains("res-1001");
        });
        var ids = IntStream.rangeClosed(1, 1001).mapToObj(i -> "res-" + i).toList();
        assertThat(service.existsByParentRoleCodeAndSysResIds("001002", List.of())).isFalse();
        assertThat(service.existsByParentRoleCodeAndSysResIds("001002", ids.subList(0, 100))).isFalse();
        verify(mapper).exists(any());
        assertThat(service.existsByParentRoleCodeAndSysResIds("001002", ids)).isTrue();
        verify(mapper, times(3)).exists(any());
    }

    @Test
    void permissionIsUniqueAcrossTreesAndCanExcludeTheEditedResource() {
        var configuration = new MybatisConfiguration();
        configuration.addMapper(SysResMapper.class);
        var mapper = mock(SysResMapper.class);
        var service = new SysResService(mock(SysResConvert.class));
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        String permission = "Admin:Stock:Inbound:Page";
        when(mapper.exists(any())).thenAnswer(call -> {
            LambdaQueryWrapper<SysRes> query = call.getArgument(0);
            var sql = configuration.getMappedStatement(SysResMapper.class.getName() + ".selectCount")
                    .getBoundSql(Map.of(Constants.WRAPPER, query)).getSql();
            assertThat(sql).contains("permission = ?").containsPattern("deleted\\s*=\\s*0")
                    .doesNotContain("enabled", "parent_id");
            if (sql.contains("sys_res_id <> ?")) {
                assertThat(query.getParamNameValuePairs().values()).containsExactlyInAnyOrder(permission, "current");
                return false;
            }
            assertThat(query.getParamNameValuePairs().values()).containsExactly(permission);
            return true;
        });
        assertThat(service.existsByPermission(permission, null)).isTrue();
        assertThat(service.existsByPermission(permission, "current")).isFalse();
    }

    @Test
    void gapLookupOnlyReadsCodesOfUndeletedDirectSiblingsIncludingDisabledOnes() {
        var configuration = new MybatisConfiguration();
        configuration.addMapper(SysOrgMapper.class);
        var mapper = mock(SysOrgMapper.class);
        var service = new SysOrgService();
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        when(mapper.selectObjs(any())).thenAnswer(call -> {
            LambdaQueryWrapper<SysOrg> query = call.getArgument(0);
            var sql = configuration.getMappedStatement(SysOrgMapper.class.getName() + ".selectObjs")
                    .getBoundSql(Map.of(Constants.WRAPPER, query)).getSql().replaceAll("\\s+", " ");
            assertThat(sql).contains("SELECT sys_org_code FROM sys_org").containsPattern("deleted\\s*=\\s*0")
                    .doesNotContain("enabled");
            assertThat(sql).contains("parent_id = ?");
            assertThat(query.getParamNameValuePairs().values()).containsExactly("Org");
            return List.of("001001");
        });
        assertThat(service.listActiveCodesByParentId("Org")).containsExactly("001001");
    }

    @Test
    void readsOnlyValidDistinctExtraCodesFromUndeletedRowsOfTheCurrentIdentity() {
        var configuration = new MybatisConfiguration();
        configuration.addMapper(SysRightsExtraMapper.class);
        var mapper = mock(SysRightsExtraMapper.class);
        var service = new SysRightsExtraService();
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        when(mapper.selectObjs(any())).thenAnswer(call -> {
            LambdaQueryWrapper<SysRightsExtra> query = call.getArgument(0);
            var sql = configuration.getMappedStatement(SysRightsExtraMapper.class.getName() + ".selectObjs")
                    .getBoundSql(Map.of(Constants.WRAPPER, query)).getSql().replaceAll("\\s+", " ");
            assertThat(sql).contains("SELECT sys_org_code FROM sys_rights_extra", "sys_rights_id = ?",
                            "sys_org_code IS NOT NULL", "sys_org_code <> ?")
                    .containsPattern("deleted\\s*=\\s*0").doesNotContainIgnoringCase("JOIN");
            assertThat(query.getParamNameValuePairs().values()).containsExactlyInAnyOrder("right", "");
            return List.of("001002", "001002", "001003", "001000", "002", "invalid", "003 ");
        });

        assertThat(service.listOrgCodesBySysRightsId("right")).containsExactlyInAnyOrder("001002", "001003");
    }

    @Test
    void revokesAllLiveGrantsForOneOrganizationEvenWhenNoRowsMatch() {
        var configuration = new MybatisConfiguration();
        var config = GlobalConfigUtils.defaults();
        config.getDbConfig().setLogicDeleteValue("NULL");
        GlobalConfigUtils.setGlobalConfig(configuration, config);
        configuration.addMapper(SysRightsExtraMapper.class);
        var mapper = mock(SysRightsExtraMapper.class);
        var service = new SysRightsExtraService();
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        when(mapper.delete(any())).thenAnswer(call -> {
            LambdaQueryWrapper<SysRightsExtra> query = call.getArgument(0);
            var sql = configuration.getMappedStatement(SysRightsExtraMapper.class.getName() + ".delete")
                    .getBoundSql(Map.of(Constants.WRAPPER, query)).getSql().replaceAll("\\s+", " ");
            assertThat(sql).contains("UPDATE sys_rights_extra", "sys_org_id = ?")
                    .containsPattern("(?i)SET deleted\\s*=\\s*NULL WHERE deleted\\s*=\\s*0")
                    .doesNotContain("sys_rights_id", "sys_org_code", "enabled");
            assertThat(query.getParamNameValuePairs().values()).containsExactly("Org");
            return 0;
        });

        service.deleteBySysOrgId("Org");
        verify(mapper).delete(any());
    }

    @Test
    void protectsDisabledAdministratorIdentitiesButLocksOnlyEffectiveAdministrators() {
        var configuration = new MybatisConfiguration();
        String xml = "mapper/rights/SysRightsMapper.xml";
        new XMLMapperBuilder(SysRightsMapper.class.getClassLoader().getResourceAsStream(xml), configuration,
                xml, configuration.getSqlFragments()).parse();
        String prefix = SysRightsMapper.class.getName() + ".";
        var protectedUser = configuration.getMappedStatement(prefix + "hasAdministratorIdentity")
                .getBoundSql(Map.of("userId", "user"));
        assertThat(protectedUser.getSql()).contains("r.deleted = 0", "sr.sys_role_code = ?")
                .doesNotContain("enabled");
        assertThat(protectedUser.getAdditionalParameter("adminCode")).isEqualTo("001");
        var locked = configuration.getMappedStatement(prefix + "lockActiveAdministratorUserIds")
                .getBoundSql(Map.of());
        assertThat(locked.getSql()).contains("sr.enabled = 1", "u.enabled = 1", "r.enabled = 1",
                "o.enabled = 1", "o.sys_org_code = ?", "ORDER BY r.sys_user_id FOR UPDATE");
        assertThat(locked.getAdditionalParameter("rootCode")).isEqualTo("001");
        assertThat(configuration.getMappedStatement(prefix + "getBySysUserIdAndSysRightsId")
                .getBoundSql(Map.of("sysUserId", "user", "sysRightsId", "current")).getSql())
                .contains("r.data_scope", "r.sys_rights_id = ?");
    }

    @Test
    void logicalKeyIncludesDisabledAssignmentsAndExcludesDeletedOnes() {
        var configuration = new MybatisConfiguration();
        configuration.addMapper(SysRightsMapper.class);
        var mapper = mock(SysRightsMapper.class);
        var service = new SysRightsService();
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        when(mapper.exists(any())).thenAnswer(call -> {
            LambdaQueryWrapper<SysRights> query = call.getArgument(0);
            String sql = configuration.getMappedStatement(SysRightsMapper.class.getName() + ".selectCount")
                    .getBoundSql(Map.of(Constants.WRAPPER, query)).getSql();
            assertThat(sql).contains("sys_user_id = ?", "sys_org_id = ?", "sys_role_id = ?")
                    .containsPattern("deleted\\s*=\\s*0").doesNotContain("enabled", "ORDER BY");
            assertThat(query.getParamNameValuePairs().values()).containsExactlyInAnyOrder("user", "org", "role");
            return true;
        });

        assertThat(service.existsByLogicalKey("user", "org", "role")).isTrue();
    }

    @Test
    void mapsRightsColumnsAndFiltersDeletedRowsInGeneratedRead() {
        var configuration = new MybatisConfiguration();
        configuration.addMapper(SysRightsMapper.class);

        var table = TableInfoHelper.getTableInfo(SysRights.class);
        assertThat(table.getTableName()).isEqualTo("sys_rights");
        assertThat(table.getKeyProperty()).isEqualTo("sysRightsId");
        assertThat(table.getKeyColumn()).isEqualTo("sys_rights_id");
        assertThat(table.getFieldList()).extracting(TableFieldInfo::getColumn)
                .containsExactlyInAnyOrder("sys_user_id", "sys_org_id", "sys_role_id", "data_scope", "enabled",
                        "create_id", "create_time", "update_id", "update_time", "version", "deleted");

        var selectById = configuration.getMappedStatement(SysRightsMapper.class.getName() + ".selectById");
        assertThat(selectById.getBoundSql("rights-id").getSql())
                .contains("FROM sys_rights")
                .containsPattern("sys_rights_id\\s*=\\s*\\?")
                .containsPattern("deleted\\s*=\\s*0");
    }
}
