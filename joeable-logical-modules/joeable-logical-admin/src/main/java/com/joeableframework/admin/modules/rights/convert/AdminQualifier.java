package com.joeableframework.admin.modules.rights.convert;

import com.joeableframework.admin.modules.rights.convert.qualifier.SysUserCode;
import com.joeableframework.admin.modules.rights.convert.qualifier.SysUserName;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;
import org.mapstruct.Context;

@UtilityClass
public class AdminQualifier {

    @SysUserName
    public static @Nullable String getSysUserNameById(@Nullable String sysUserId, @Context AdminNameContext context) {
        var user = context.getUser(sysUserId);
        return user == null ? null : user.getSysUserName();
    }

    @SysUserCode
    public static @Nullable String getSysUserCodeById(@Nullable String sysUserId, @Context AdminNameContext context) {
        var user = context.getUser(sysUserId);
        return user == null ? null : user.getSysUserCode();
    }
}
