package com.joeableframework.admin.modules.rights.facade;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** 登录用户只能通过账号主键读取该账号当前使用的头像。 */
public interface ISysUserAvatarFacade {

    void doGetAvatar(String sysUserId, Boolean thumbnail, HttpServletResponse response) throws IOException;
}
