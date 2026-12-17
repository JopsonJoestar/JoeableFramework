package com.joeableframework.website.ecwms;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.modules.rights.convert.SysUserConvert;
import com.joeableframework.admin.modules.rights.domain.entity.SysUser;
import com.joeableframework.admin.modules.rights.event.SysUserDisplayChanged;
import com.joeableframework.admin.modules.rights.listener.SysUserDisplayCacheListener;
import com.joeableframework.admin.modules.rights.mapper.SysUserMapper;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.admin.modules.rights.service.impl.SysUserService;
import com.joeableframework.website.ecwms.config.SysUserDisplayCacheConfiguration;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCache;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminNameCacheTest {

    @TestConfiguration(proxyBeanMethods = false)
    @EnableCaching
    @EnableTransactionManagement
    static class CacheConfig {
    }

    @Test
    void cachesOnlyFoundUsersAndEvictsOnlyTheCommittedId() throws SQLException {
        var caches = new ConcurrentMapCacheManager(AdminConstant.SYS_USER_DISPLAY_CACHE);
        var cache = caches.getCache(AdminConstant.SYS_USER_DISPLAY_CACHE);
        var dataSource = mock(DataSource.class);
        when(dataSource.getConnection()).thenAnswer(call -> mock(Connection.class));
        var tx = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        var mapper = mock(SysUserMapper.class);
        var user = new SysUser();
        user.setSysUserId("AbC");
        user.setSysUserName("原姓名");
        when(mapper.selectOne(any(), eq(true))).thenReturn(user, user, null, null);

        try (var context = createContext(mapper, caches)) {
            var service = context.getBean(ISysUserService.class);
            assertThat(service.getDisplayById(null)).isNull();
            assertThat(service.getDisplayById(" ")).isNull();
            var first = service.getDisplayById("ABC");
            assertThat(first.getSysUserName()).isEqualTo("原姓名");
            cache.put("another", first);
            user.setSysUserName("新姓名");
            tx.executeWithoutResult(status -> {
                context.publishEvent(new SysUserDisplayChanged("AbC"));
                status.setRollbackOnly();
            });
            assertThat(service.getDisplayById("abc")).isSameAs(first);
            verify(mapper).selectOne(any(), eq(true));
            tx.executeWithoutResult(status -> {
                context.publishEvent(new SysUserDisplayChanged("AbC"));
                assertThat(cache.get("abc")).isNotNull();
            });
            assertThat(cache.get("abc")).isNull();
            assertThat(cache.get("another")).isNotNull();
            assertThat(service.getDisplayById("abc").getSysUserName()).isEqualTo("新姓名");
            assertThat(service.getDisplayById("missing")).isNull();
            assertThat(service.getDisplayById("missing")).isNull();
            verify(mapper, times(4)).selectOne(any(), eq(true));
        }
    }

    @Test
    void toleratesCacheFailuresOnlyForDisplayData() {
        var caches = mock(CacheManager.class);
        var cache = mock(Cache.class);
        var failure = new IllegalStateException("cache unavailable");
        when(cache.getName()).thenReturn(AdminConstant.SYS_USER_DISPLAY_CACHE);
        when(caches.getCache(AdminConstant.SYS_USER_DISPLAY_CACHE)).thenReturn(cache);
        when(cache.get("abc")).thenThrow(failure);
        doThrow(failure).when(cache).put(eq("abc"), any());
        var mapper = mock(SysUserMapper.class);
        var user = new SysUser();
        user.setSysUserId("abc");
        when(mapper.selectOne(any(), eq(true))).thenReturn(user);
        try (var context = createContext(mapper, caches)) {
            var display = context.getBean(ISysUserService.class).getDisplayById("abc");
            assertThat(display.getSysUserId()).isEqualTo("abc");
            verify(cache).put("abc", display);
            var handler = context.getBean(SysUserDisplayCacheConfiguration.class).errorHandler();
            handler.handleCacheEvictError(failure, cache, "abc");
            var other = new ConcurrentMapCache("other");
            assertThatThrownBy(() -> handler.handleCacheGetError(failure, other, "abc")).isSameAs(failure);
            assertThatThrownBy(() -> handler.handleCachePutError(failure, other, "abc", display)).isSameAs(failure);
            assertThatThrownBy(() -> handler.handleCacheEvictError(failure, other, "abc")).isSameAs(failure);
        }
    }

    private AnnotationConfigApplicationContext createContext(SysUserMapper mapper, CacheManager caches) {
        new MybatisConfiguration().addMapper(SysUserMapper.class);
        var context = new AnnotationConfigApplicationContext();
        context.register(CacheConfig.class, SysUserDisplayCacheConfiguration.class, SysUserDisplayCacheListener.class);
        context.registerBean(CacheManager.class, () -> caches);
        context.registerBean(SysUserMapper.class, () -> mapper);
        context.registerBean(SysUserConvert.class, () -> Mappers.getMapper(SysUserConvert.class));
        context.registerBean(SysUserService.class);
        context.refresh();
        return context;
    }
}
