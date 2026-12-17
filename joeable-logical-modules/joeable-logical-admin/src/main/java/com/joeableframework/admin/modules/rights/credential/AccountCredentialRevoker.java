package com.joeableframework.admin.modules.rights.credential;

public interface AccountCredentialRevoker {

    /** 同步撤销账号的全部登录会话和待确认票据，失败时由调用方事务回滚。 */
    void revokeAllByUserId(String sysUserId);
}
