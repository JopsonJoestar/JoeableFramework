package com.joeableframework.core.constant;

public final class AccessLogConstant {

    public static final String PATH_ATTRIBUTE = "joeable.accessLogPath";
    public static final String DEFAULT_PATTERN = "%t %a %m %{" + PATH_ATTRIBUTE + "}r %s %{ms}Tms %B";

    private AccessLogConstant() {
    }
}
