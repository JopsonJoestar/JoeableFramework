package com.joeableframework.mybatisplus.handler;

import com.baomidou.mybatisplus.core.enums.SqlMethod;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.joeableframework.core.security.LoginUserIdProvider;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlCommandType;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.reflection.MetaObject;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

@Intercepts(@Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class}))
public final class AuditMetaObjectHandler implements MetaObjectHandler, Interceptor {

    private final LoginUserIdProvider loginUserIdProvider;

    public AuditMetaObjectHandler() {
        this(null);
    }

    public AuditMetaObjectHandler(LoginUserIdProvider loginUserIdProvider) {
        this.loginUserIdProvider = loginUserIdProvider;
    }

    @Override
    public void insertFill(MetaObject metaObject) {
        if (!(metaObject.getOriginalObject() instanceof CrudEntity entity)) {
            return;
        }

        if (entity.getCreateId() == null) {
            getLoginUserId().ifPresent(entity::setCreateId);
        }
        LocalDateTime now = LocalDateTime.now();
        if (entity.getCreateTime() == null) {
            entity.setCreateTime(now);
        }
        if (entity.getUpdateTime() == null) {
            entity.setUpdateTime(now);
        }
        if (entity.getVersion() == null) {
            entity.setVersion(0L);
        }
        if (entity.getDeleted() == null) {
            entity.setDeleted(0);
        }
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        if (metaObject.getOriginalObject() instanceof CrudEntity entity) {
            entity.setUpdateTime(LocalDateTime.now());
        }
    }

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        Object[] arguments = invocation.getArgs();
        MappedStatement mappedStatement = (MappedStatement) arguments[0];
        String mappedStatementId = mappedStatement.getId();
        if (mappedStatement.getSqlCommandType() == SqlCommandType.UPDATE
                && (mappedStatementId.endsWith("." + SqlMethod.UPDATE_BY_ID.getMethod())
                || mappedStatementId.endsWith("." + SqlMethod.UPDATE.getMethod()))
                && arguments[1] instanceof Map<?, ?> parameters
                && parameters.containsKey(Constants.ENTITY)
                && parameters.get(Constants.ENTITY) instanceof CrudEntity entity) {
            // Fill before NOT_NULL is evaluated during SQL generation.
            getLoginUserId().ifPresent(entity::setUpdateId);
        }
        return invocation.proceed();
    }

    private Optional<String> getLoginUserId() {
        return loginUserIdProvider == null ? Optional.empty() : loginUserIdProvider.getLoginUserId();
    }
}
