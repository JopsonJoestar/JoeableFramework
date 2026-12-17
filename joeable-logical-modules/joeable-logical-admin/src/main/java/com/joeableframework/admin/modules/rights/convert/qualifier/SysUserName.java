package com.joeableframework.admin.modules.rights.convert.qualifier;

import org.mapstruct.Qualifier;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 用户 ID 转用户名称。 */
@Documented
@Qualifier
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.CLASS)
public @interface SysUserName {
}
