package com.joeableframework.website.ecwms;

import com.alibaba.druid.spring.boot4.autoconfigure.DruidDataSourceAutoConfigure;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.joeableframework.admin.common.constant.AdminLoginProperties;
import com.joeableframework.admin.modules.basedata.controller.SysDictController;
import com.joeableframework.admin.modules.basedata.controller.SysDictItemController;
import com.joeableframework.admin.modules.basedata.controller.SysFileController;
import com.joeableframework.admin.modules.basedata.convert.SysDictConvert;
import com.joeableframework.admin.modules.basedata.convert.SysDictItemConvert;
import com.joeableframework.admin.modules.basedata.convert.SysFileConvert;
import com.joeableframework.admin.modules.basedata.facade.ISysDictFacade;
import com.joeableframework.admin.modules.basedata.facade.ISysDictItemFacade;
import com.joeableframework.admin.modules.basedata.facade.ISysFileFacade;
import com.joeableframework.admin.modules.basedata.facade.support.SysDictEnumRegistry;
import com.joeableframework.admin.modules.basedata.file.SysFileRecorder;
import com.joeableframework.admin.modules.basedata.file.SysFileUploader;
import com.joeableframework.admin.modules.basedata.mapper.SysDictItemMapper;
import com.joeableframework.admin.modules.basedata.mapper.SysDictMapper;
import com.joeableframework.admin.modules.basedata.mapper.SysFileMapper;
import com.joeableframework.admin.modules.basedata.mapper.SysFilePartMapper;
import com.joeableframework.admin.modules.basedata.service.ISysDictItemService;
import com.joeableframework.admin.modules.basedata.service.ISysDictService;
import com.joeableframework.admin.modules.basedata.service.ISysFilePartService;
import com.joeableframework.admin.modules.basedata.service.ISysFileService;
import com.joeableframework.admin.modules.logging.controller.SysLogController;
import com.joeableframework.admin.modules.logging.convert.SysLogConvert;
import com.joeableframework.admin.modules.logging.convert.SysLoginLogConvert;
import com.joeableframework.admin.modules.logging.facade.ISysLogFacade;
import com.joeableframework.admin.modules.logging.filter.TraceIdFilter;
import com.joeableframework.admin.modules.logging.mapper.SysLogMapper;
import com.joeableframework.admin.modules.logging.mapper.SysLoginLogMapper;
import com.joeableframework.admin.modules.logging.recorder.AdminSysLogWriter;
import com.joeableframework.admin.modules.logging.recorder.SysLoginLogRecorder;
import com.joeableframework.admin.modules.logging.service.ISysLogService;
import com.joeableframework.admin.modules.rights.controller.SysOrgController;
import com.joeableframework.admin.modules.rights.controller.SysResController;
import com.joeableframework.admin.modules.rights.controller.SysRightsController;
import com.joeableframework.admin.modules.rights.controller.SysRoleAuthController;
import com.joeableframework.admin.modules.rights.controller.SysRoleController;
import com.joeableframework.admin.modules.rights.controller.SysUserController;
import com.joeableframework.admin.modules.rights.convert.SysOrgConvert;
import com.joeableframework.admin.modules.rights.convert.SysResConvert;
import com.joeableframework.admin.modules.rights.convert.SysRightsConvert;
import com.joeableframework.admin.modules.rights.convert.SysRoleConvert;
import com.joeableframework.admin.modules.rights.convert.SysUserConvert;
import com.joeableframework.admin.modules.rights.credential.AccountCredentialRevoker;
import com.joeableframework.admin.modules.rights.facade.ISysOrgFacade;
import com.joeableframework.admin.modules.rights.facade.ISysResFacade;
import com.joeableframework.admin.modules.rights.facade.ISysRightsFacade;
import com.joeableframework.admin.modules.rights.facade.ISysRoleAuthFacade;
import com.joeableframework.admin.modules.rights.facade.ISysRoleFacade;
import com.joeableframework.admin.modules.rights.facade.ISysUserFacade;
import com.joeableframework.admin.modules.rights.handler.RightsExceptionHandler;
import com.joeableframework.admin.modules.rights.importer.SysResImportPlanner;
import com.joeableframework.admin.modules.rights.mapper.SysOrgMapper;
import com.joeableframework.admin.modules.rights.mapper.SysResMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRightsExtraMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRightsMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRoleAuthMapper;
import com.joeableframework.admin.modules.rights.mapper.SysRoleMapper;
import com.joeableframework.admin.modules.rights.mapper.SysUserMapper;
import com.joeableframework.admin.modules.rights.service.ISysOrgService;
import com.joeableframework.admin.modules.rights.service.ISysResService;
import com.joeableframework.admin.modules.rights.service.ISysRightsExtraService;
import com.joeableframework.admin.modules.rights.service.ISysRightsService;
import com.joeableframework.admin.modules.rights.service.ISysRoleAuthService;
import com.joeableframework.admin.modules.rights.service.ISysRoleService;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.admin.modules.rights.validation.SysResValidator;
import com.joeableframework.admin.modules.system.audit.LoginAuditAdvice;
import com.joeableframework.admin.modules.system.audit.LoginAuditRecorder;
import com.joeableframework.admin.modules.system.controller.LoginController;
import com.joeableframework.admin.modules.system.controller.ProfileController;
import com.joeableframework.admin.modules.system.convert.LoginAuditConvert;
import com.joeableframework.admin.modules.system.convert.ProfileConvert;
import com.joeableframework.admin.modules.system.facade.ILoginFacade;
import com.joeableframework.admin.modules.system.facade.IProfileFacade;
import com.joeableframework.admin.modules.system.security.AdminUserDetailsLoader;
import com.joeableframework.admin.modules.system.security.BearerTokenAuthenticationProvider;
import com.joeableframework.admin.modules.system.session.LoginCredentialStore;
import com.joeableframework.core.handler.GlobalExceptionHandler;
import com.joeableframework.core.logging.ISysLogRecordService;
import com.joeableframework.core.logging.SysLogAspect;
import com.joeableframework.core.logging.SysLogRecorder;
import com.joeableframework.website.ecwms.config.AdminFileAccessAdapter;
import com.joeableframework.website.ecwms.config.EcwmsDirectory;
import jakarta.validation.Validator;
import javax.sql.DataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.dromara.x.file.storage.core.FileStorageService;
import org.dromara.x.file.storage.core.recorder.FileRecorder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mybatis.spring.mapper.MapperFactoryBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

@SpringJUnitWebConfig(AdminAutoConfigurationTest.TestConfiguration.class)
@MockitoBean(types = LettuceConnectionFactory.class)
class AdminAutoConfigurationTest {

    @Import({EcwmsDirectory.class, AdminFileAccessAdapter.class})
    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(exclude = {DruidDataSourceAutoConfigure.class, DataSourceAutoConfiguration.class})
    static class TestConfiguration {

        @Bean
        DataSource dataSource() {
            return mock(DataSource.class);
        }
    }

    @Test
    void discoversAdminComponentsOnce(@Autowired ApplicationContext context) {
        assertThat(context.getBean(FileStorageService.class).getFileRecorder())
                .isSameAs(context.getBean(SysFileRecorder.class));
        assertThat(context.getBean(AccountCredentialRevoker.class)).isSameAs(context.getBean(LoginCredentialStore.class));
        assertThat(context.getBean(LoginAuditRecorder.class)).isSameAs(context.getBean(SysLoginLogRecorder.class));
        assertThat(context.getBean(ISysLogRecordService.class)).isSameAs(context.getBean(AdminSysLogWriter.class));
        for (Class<?> type : List.of(SysDictController.class, SysDictItemController.class, SysDictEnumRegistry.class,
                FileStorageService.class, FileRecorder.class,
                SysFileController.class, ISysFileFacade.class, ISysFileService.class, ISysFilePartService.class,
                SysLogController.class, ISysLogFacade.class, ISysLogService.class, TraceIdFilter.class,
                ISysLogRecordService.class, SysLogRecorder.class, SysLogAspect.class,
                ISysDictFacade.class, ISysDictItemFacade.class, ISysDictService.class, ISysDictItemService.class,
                AdminLoginProperties.class, LoginController.class, ILoginFacade.class, LoginAuditAdvice.class,
                AccountCredentialRevoker.class, LoginAuditRecorder.class,
                ProfileController.class, IProfileFacade.class,
                AdminUserDetailsLoader.class, LoginCredentialStore.class, GlobalExceptionHandler.class,
                RightsExceptionHandler.class, ISysRightsExtraService.class,
                SysUserController.class, ISysUserFacade.class, ISysUserService.class,
                SysOrgController.class, ISysOrgFacade.class, ISysOrgService.class,
                SysRoleController.class, ISysRoleFacade.class, ISysRoleService.class,
                SysRoleAuthController.class, ISysRoleAuthFacade.class, ISysRoleAuthService.class,
                SysRightsController.class, ISysRightsFacade.class, ISysRightsService.class,
                SysResController.class, ISysResFacade.class, ISysResService.class,
                SysResValidator.class, SysResImportPlanner.class, SysFileUploader.class)) {
            assertThat(context.getBeanNamesForType(type)).as(type.getSimpleName()).hasSize(1);
        }
        assertThat(context.getBeansOfType(BearerTokenAuthenticationProvider.class)).isEmpty();
    }

    @Test
    void discoversBaseDataComponents(@Autowired ApplicationContext context) throws ClassNotFoundException {
        String base = "com.joeableframework.ecwms.modules.basedata.";
        for (String name : List.of("Unit", "Country", "Currency", "Customer", "CustomerRole", "CustomerRelation",
                "CustomerContact", "CustomerBank", "Vehicle", "Warehouse", "WarehouseEntruster", "WareZone",
                "WareBin", "Pack", "Sku", "SkuPack", "SkuBarcode", "ExtFieldConfig")) {
            for (String type : List.of("mapper." + name + "Mapper", "service.I" + name + "Service")) {
                assertThat(context.getBeanNamesForType(Class.forName(base + type))).as(type).hasSize(1);
            }
        }
        assertThat(context.getBeanNamesForType(EcwmsDirectory.class)).hasSize(1);
    }

    @Test
    void assemblesTheTenOutboundTables(@Autowired ApplicationContext context) throws ClassNotFoundException {
        var base = "com.joeableframework.ecwms.modules.locout.";
        for (var name : List.of("LocoutOrder", "LocoutOrderItem", "LocoutJobWave", "LocoutJob", "LocoutJobAttachment",
                "LocoutJobTaskItem", "LocoutJobPickItem", "LocoutJobReviewItem", "LocoutLoad", "LocoutLoadItem")) {
            for (var type : List.of("mapper." + name + "Mapper", "service.I" + name + "Service")) {
                assertThat(context.getBeanNamesForType(Class.forName(base + type))).as(type).hasSize(1);
            }
        }
    }

    @Test
    void bindsBillingServicesAndEveryDeclaredQuery(@Autowired ApplicationContext context,
                                                    @Autowired SqlSessionFactory factory) throws ClassNotFoundException {
        var base = "com.joeableframework.ecwms.modules.cost.";
        for (var name : List.of("CostContract", "CostContractRate", "CostRate", "CostRateRange", "CostRentDay",
                "Cost", "CostItem", "CostItemRate")) {
            var mapper = Class.forName(base + "mapper." + name + "Mapper");
            assertThat(context.getBeanNamesForType(mapper)).as(name).hasSize(1);
            assertThat(context.getBeanNamesForType(Class.forName(base + "service.I" + name + "Service"))).as(name).hasSize(1);
            for (var method : mapper.getDeclaredMethods()) {
                var statement = mapper.getName() + "." + method.getName();
                assertThat(factory.getConfiguration().hasStatement(statement)).as(statement).isTrue();
            }
        }
    }

    @Test
    void discoversEcwmsAndAdminDictionariesTogether(@Autowired SysDictEnumRegistry registry) {
        assertThat(registry.getConflicts()).isEmpty();
        var definitions = registry.getDefinitions();
        assertThat(definitions).containsKeys("SYS_ORG_TYPE", "DATA_SCOPE", "LOCOUT_STATUS", "COST_DIRECTION",
                "LOCOUT_ORDER_STATUS", "WAVE_STATUS", "COST_STATUS", "COST_TYPE", "RENT_START",
                "CHARGE_SCOPE", "COST_FORMULA", "MINIMUM_CYCLE");
        var warehouse = definitions.values().stream()
                .filter(definition -> definition.getItems().values().stream().anyMatch(item ->
                        item.getClass().getPackageName().equals("com.joeableframework.ecwms.common.enums")))
                .toList();
        assertThat(warehouse).hasSize(51);
        assertThat(warehouse.stream().mapToInt(definition -> definition.getItems().size()).sum()).isEqualTo(317);
    }

    @Test
    void keepsOperationAndLoginLogExecutorsSeparate(@Autowired ApplicationContext context) {
        var operations = context.getBean("joeableSysLogExecutor", ThreadPoolTaskExecutor.class);
        var logins = context.getBean("sysLoginLogExecutor", ThreadPoolTaskExecutor.class);

        assertThat(operations).isNotSameAs(logins);
        assertThat(operations.getThreadNamePrefix()).isEqualTo("joeable-sys-log-");
        assertThat(logins.getThreadNamePrefix()).isEqualTo("joeable-login-log-");
    }

    @ParameterizedTest
    @ValueSource(strings = {"failureWindow", "lockDuration", "ticketTtl", "sessionTtl"})
    void validatesEachLoginDuration(String field, @Autowired Validator validator) {
        for (Duration value : Arrays.asList(null, Duration.ofMillis(-1), Duration.ZERO, Duration.ofMillis(999))) {
            assertThat(validator.validateValue(AdminLoginProperties.class, field, value))
                    .as("%s = %s", field, value).singleElement().satisfies(violation -> {
                        assertThat(violation.getPropertyPath().toString()).isEqualTo(field);
                        assertThat(violation.getMessage()).isEqualTo("登录相关时长必须至少为一秒");
                    });
        }
        assertThat(validator.validateValue(AdminLoginProperties.class, field, Duration.ofSeconds(1))).isEmpty();
    }

    @Test
    void reusableBusinessKeysRequireSqlNullOnDelete(@Autowired SqlSessionFactory sqlSessionFactory) {
        var configuration = sqlSessionFactory.getConfiguration();
        var db = GlobalConfigUtils.getGlobalConfig(configuration).getDbConfig();
        assertThat(db.getLogicNotDeleteValue()).isEqualTo("0");
        assertThat(db.getLogicDeleteValue()).isEqualToIgnoringCase("NULL");
        for (var mapper : List.of(SysUserMapper.class, SysRoleMapper.class, SysOrgMapper.class, SysResMapper.class,
                SysRightsMapper.class, SysRightsExtraMapper.class, SysRoleAuthMapper.class, SysDictMapper.class,
                SysDictItemMapper.class)) {
            var statement = configuration.getMappedStatement(mapper.getName() + ".deleteById");
            assertThat(statement.getBoundSql("id").getSql().replaceAll("\\s+", "")).as(mapper.getSimpleName())
                    .containsIgnoringCase("deleted=null").contains("deleted=0");
        }
    }

    @Test
    void separatesMyBatisMappersFromMapStructConverters(@Autowired ApplicationContext context,
                                                       @Autowired SqlSessionFactory sqlSessionFactory) {
        var configuration = sqlSessionFactory.getConfiguration();
        for (Class<?> type : List.of(SysDictMapper.class, SysDictItemMapper.class,
                SysFileMapper.class, SysFilePartMapper.class, SysLogMapper.class, SysLoginLogMapper.class,
                SysOrgMapper.class, SysResMapper.class, SysRightsExtraMapper.class,
                SysRightsMapper.class, SysRoleAuthMapper.class, SysRoleMapper.class, SysUserMapper.class)) {
            String[] names = context.getBeanNamesForType(type);
            assertThat(names).as(type.getSimpleName()).hasSize(1);
            assertThat(context.getBean("&" + names[0])).isInstanceOf(MapperFactoryBean.class);
            assertThat(configuration.hasMapper(type)).as(type.getSimpleName()).isTrue();
        }
        for (Class<?> type : List.of(SysDictConvert.class, SysDictItemConvert.class, SysFileConvert.class,
                SysLogConvert.class, SysLoginLogConvert.class, LoginAuditConvert.class, ProfileConvert.class,
                SysOrgConvert.class, SysResConvert.class, SysRightsConvert.class,
                SysRoleConvert.class, SysUserConvert.class)) {
            assertThat(context.getBeanNamesForType(type)).as(type.getSimpleName()).hasSize(1);
            assertThat(context.getBean(type).getClass()).hasAnnotation(Component.class);
            assertThat(configuration.hasMapper(type)).as(type.getSimpleName()).isFalse();
        }
    }
}
