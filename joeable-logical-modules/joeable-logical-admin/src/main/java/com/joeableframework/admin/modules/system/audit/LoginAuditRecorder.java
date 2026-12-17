package com.joeableframework.admin.modules.system.audit;

import com.joeableframework.admin.modules.system.domain.audit.LoginAuditContext;

public interface LoginAuditRecorder {

    /** 在请求结束前取得快照，异步写入时不再访问请求上下文。 */
    void record(LoginAuditContext audit);
}
