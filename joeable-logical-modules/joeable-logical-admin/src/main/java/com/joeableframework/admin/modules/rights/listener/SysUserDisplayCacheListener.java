package com.joeableframework.admin.modules.rights.listener;

import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.modules.rights.event.SysUserDisplayChanged;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class SysUserDisplayCacheListener {

    @TransactionalEventListener
    @CacheEvict(cacheNames = AdminConstant.SYS_USER_DISPLAY_CACHE,
            key = "#p0.sysUserId.toLowerCase(T(java.util.Locale).ROOT)")
    public void evict(SysUserDisplayChanged event) {
        // 仅在事务提交后由 Spring Cache 清除该用户的展示信息。
    }
}
