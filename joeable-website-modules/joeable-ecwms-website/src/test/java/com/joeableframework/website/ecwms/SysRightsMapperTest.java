package com.joeableframework.website.ecwms;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableFieldInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.joeableframework.admin.modules.rights.domain.entity.SysRights;
import com.joeableframework.admin.modules.rights.mapper.SysRightsMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SysRightsMapperTest {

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
