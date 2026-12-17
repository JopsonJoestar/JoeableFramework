package com.joeableframework.datascope.authorization;

import org.jspecify.annotations.Nullable;

import java.util.regex.Pattern;

/** 组织编码由 1 至 16 段组成，每段为 001 至 999 的三位数字。 */
public final class SysOrgCodePath {

    public static final int SEGMENT_LENGTH = 3;
    public static final int MAX_DEPTH = 16;
    public static final int MAX_SEQUENCE = 999;

    /** 完整路径表达式，供 Java 和数据库正则匹配共用。 */
    public static final String REGEX = "\\A(?:(?!%s)[0-9]{%s}){1,%s}\\z"
            .formatted("0".repeat(SEGMENT_LENGTH), SEGMENT_LENGTH, MAX_DEPTH);

    private static final Pattern PATTERN = Pattern.compile(REGEX);

    private SysOrgCodePath() {
    }

    public static boolean isValid(@Nullable String code) {
        return code != null && PATTERN.matcher(code).matches();
    }
}
