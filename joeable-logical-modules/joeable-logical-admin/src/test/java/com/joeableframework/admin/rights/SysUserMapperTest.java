package com.joeableframework.admin.rights;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.joeableframework.admin.modules.rights.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SysUserMapperTest {

    @Test
    void onlyGenericUserQueriesAreRegistered() {
        var configuration = new MybatisConfiguration();
        configuration.addMapper(SysUserMapper.class);
        String prefix = SysUserMapper.class.getName() + ".";
        assertThat(configuration.hasStatement(prefix + "listManageablePage")).isFalse();
        assertThat(configuration.hasStatement(prefix + "existsManageableUserBySysUserId")).isFalse();
        assertThat(configuration.getMappedStatement(prefix + "selectList").getBoundSql(Map.of()).getSql())
                .contains("FROM sys_user").doesNotContain("JOIN", "sys_rights");
    }
}
