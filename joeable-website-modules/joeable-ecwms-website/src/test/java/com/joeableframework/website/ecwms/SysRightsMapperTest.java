package com.joeableframework.website.ecwms;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableFieldInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.joeableframework.admin.modules.rights.domain.entity.SysRights;
import com.joeableframework.admin.modules.rights.mapper.SysRightsMapper;
import com.joeableframework.admin.modules.rights.service.impl.SysRightsService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SysRightsMapperTest {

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
