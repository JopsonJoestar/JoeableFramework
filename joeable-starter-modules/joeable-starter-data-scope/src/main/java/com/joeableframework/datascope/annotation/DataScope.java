package com.joeableframework.datascope.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Applies query data scope during a synchronous Spring proxy invocation. */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface DataScope {

    String orgColumn() default "sys_org_code";

    String userColumn() default "create_id";

    /** 仅本人模式同时限定当前所属组织，额外组织仍按等值合并。 */
    boolean selfWithinOrg() default false;

    /** Exact, case-sensitive table names for standalone reads, including any schema prefix. */
    String[] ignoreTables() default {};
}
