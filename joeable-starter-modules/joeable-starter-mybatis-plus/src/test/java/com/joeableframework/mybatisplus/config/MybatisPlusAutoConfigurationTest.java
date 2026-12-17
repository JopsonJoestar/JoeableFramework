package com.joeableframework.mybatisplus.config;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.autoconfigure.MybatisPlusProperties;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import com.joeableframework.mybatisplus.mapper.CrudMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.mock.env.MockEnvironment;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MybatisPlusAutoConfigurationTest {

    private static final String UPDATE_STRATEGY = "mybatis-plus.global-config.db-config.update-strategy";

    @Test
    void defaultsToAlwaysForFullEntityUpdatesAndUsesFieldOverrides() {
        var properties = new MybatisPlusProperties();
        new MybatisPlusAutoConfiguration().joeableMybatisPlusPropertiesCustomizer(new MockEnvironment())
                .customize(properties);

        var globalConfig = properties.getGlobalConfig();
        assertThat(globalConfig.getDbConfig().getUpdateStrategy()).isEqualTo(FieldStrategy.ALWAYS);
        assertThat(globalConfig.getDbConfig().getInsertStrategy()).isEqualTo(FieldStrategy.NOT_NULL);
        assertThat(globalConfig.getDbConfig().getWhereStrategy()).isEqualTo(FieldStrategy.NOT_NULL);

        var configuration = new MybatisConfiguration();
        GlobalConfigUtils.setGlobalConfig(configuration, globalConfig);
        configuration.addMapper(CompleteUpdateMapper.class);
        var statement = configuration.getMappedStatement(CompleteUpdateMapper.class.getName() + ".updateById");

        var entity = new CompleteUpdateEntity();
        entity.id = "fixture-id";
        entity.code = "immutable-code";
        var sql = statement.getBoundSql(Map.of(Constants.ENTITY, entity));

        assertThat(sql.getSql()).contains("item_name=?").doesNotContain("item_code", "create_id",
                "create_time", "update_id", "version=");
        assertThat(sql.getParameterMappings()).anyMatch(mapping -> "et.name".equals(mapping.getProperty()));
        assertThat(entity.name).isNull();
    }

    @Test
    void deletesWriteSqlNullAndOnlyTargetActiveRows() {
        var properties = new MybatisPlusProperties();
        new MybatisPlusAutoConfiguration().joeableMybatisPlusPropertiesCustomizer(new MockEnvironment())
                .customize(properties);
        var configuration = new MybatisConfiguration();
        GlobalConfigUtils.setGlobalConfig(configuration, properties.getGlobalConfig());
        configuration.addMapper(CompleteUpdateMapper.class);
        String mapper = CompleteUpdateMapper.class.getName() + ".";

        var entity = new CompleteUpdateEntity();
        entity.id = "first";
        var single = configuration.getMappedStatement(mapper + "deleteById").getBoundSql(entity);
        var batch = configuration.getMappedStatement(mapper + "deleteByIds")
                .getBoundSql(Map.of(Constants.COLL, List.of("first", "second"), Constants.ENTITY, entity));
        var conditional = configuration.getMappedStatement(mapper + "delete")
                .getBoundSql(Map.of(Constants.WRAPPER, Wrappers.<CompleteUpdateEntity>query().eq("item_code", "code")));

        for (var statement : List.of(single, batch, conditional)) {
            assertThat(statement.getSql().replaceAll("\\s+", ""))
                    .containsIgnoringCase("deleted=null").contains("deleted=0");
        }
        var select = configuration.getMappedStatement(mapper + "selectById").getBoundSql(entity.id);
        assertThat(select.getSql()).contains("deleted=0");
    }

    @Test
    void honorsExplicitApplicationDeleteValues() {
        var environment = new MockEnvironment()
                .withProperty("mybatis-plus.global-config.db-config.logic-delete-value", "1")
                .withProperty("mybatis-plus.global-config.db-config.logic-not-delete-value", "0");
        var properties = new MybatisPlusProperties();
        Binder.get(environment).bind("mybatis-plus", Bindable.ofInstance(properties));
        new MybatisPlusAutoConfiguration().joeableMybatisPlusPropertiesCustomizer(environment).customize(properties);

        var dbConfig = properties.getGlobalConfig().getDbConfig();
        assertThat(dbConfig.getLogicDeleteValue()).isEqualTo("1");
        assertThat(dbConfig.getLogicNotDeleteValue()).isEqualTo("0");
    }

    @Test
    void honorsExplicitApplicationUpdateStrategy() {
        var environment = new MockEnvironment().withProperty(UPDATE_STRATEGY, "NOT_NULL");
        var properties = new MybatisPlusProperties();
        Binder.get(environment).bind("mybatis-plus", Bindable.ofInstance(properties));

        new MybatisPlusAutoConfiguration().joeableMybatisPlusPropertiesCustomizer(environment).customize(properties);

        assertThat(properties.getGlobalConfig().getDbConfig().getUpdateStrategy()).isEqualTo(FieldStrategy.NOT_NULL);
    }

    @TableName("complete_update_test")
    private static class CompleteUpdateEntity extends CrudEntity {
        @TableId("id")
        private String id;

        @TableField("item_name")
        private String name;

        @TableField(value = "item_code", updateStrategy = FieldStrategy.NEVER)
        private String code;
    }

    private interface CompleteUpdateMapper extends CrudMapper<CompleteUpdateEntity> {
    }
}
