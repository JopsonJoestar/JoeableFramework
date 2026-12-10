package com.joeableframework.business.admin.modules.rights.support;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

@Slf4j
@RequiredArgsConstructor
public class SysUserAccountLock {

    private static final String LOCK_NAME = "SHA2(CONCAT(DATABASE(), ':sys_user:account-write'), 256)";
    private static final String ACQUIRE_SQL = "SELECT GET_LOCK(" + LOCK_NAME + ", 3)";
    private static final String RELEASE_SQL = "SELECT RELEASE_LOCK(" + LOCK_NAME + ")";

    private final DataSource dataSource;

    public void acquire() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || !TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("账号写入锁必须在实际事务中获取");
        }

        Connection connection = DataSourceUtils.getConnection(dataSource);
        try {
            if (!DataSourceUtils.isConnectionTransactional(connection, dataSource)) {
                throw new IllegalStateException("账号写入锁必须使用事务绑定的连接");
            }
            Integer result = executeLockFunction(connection, ACQUIRE_SQL);
            if (Integer.valueOf(0).equals(result)) {
                throw new BusinessException(ResultCode.DEPENDENCY_TIMEOUT.getCode(), "账号写入繁忙，请稍后重试");
            }
            if (!Integer.valueOf(1).equals(result)) {
                throw new BusinessException(ResultCode.DEPENDENCY_ERROR.getCode(), "无法获取账号写入锁");
            }
            registerRelease(connection);
        } catch (SQLException exception) {
            log.warn("获取账号写入锁失败", exception);
            abortConnection(connection);
            throw new BusinessException(ResultCode.DEPENDENCY_ERROR.getCode(), "无法获取账号写入锁");
        } finally {
            DataSourceUtils.releaseConnection(connection, dataSource);
        }
    }

    private void registerRelease(Connection connection) {
        try {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    release(connection);
                }
            });
        } catch (RuntimeException exception) {
            release(connection);
            throw exception;
        }
    }

    private static void release(Connection connection) {
        try {
            if (Integer.valueOf(1).equals(executeLockFunction(connection, RELEASE_SQL))) {
                return;
            }
            log.warn("账号写入锁未正常释放，将终止数据库会话");
        } catch (SQLException exception) {
            log.warn("释放账号写入锁失败，将终止数据库会话", exception);
        }
        abortConnection(connection);
    }

    private static Integer executeLockFunction(Connection connection, String sql) throws SQLException {
        try (var statement = connection.createStatement();
             var result = statement.executeQuery(sql)) {
            return result.next() ? result.getObject(1, Integer.class) : null;
        }
    }

    private static void abortConnection(Connection connection) {
        try {
            connection.abort(Runnable::run);
        } catch (SQLException exception) {
            log.error("终止账号写入锁对应的数据库会话失败", exception);
        }
    }
}
