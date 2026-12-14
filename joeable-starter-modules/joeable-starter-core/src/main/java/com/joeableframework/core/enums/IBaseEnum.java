package com.joeableframework.core.enums;

import org.jspecify.annotations.Nullable;

/** 业务编码保持稳定，名称和颜色提供默认展示值。 */
public interface IBaseEnum {

    String getCode();

    String getLabel();

    default @Nullable String getColor() {
        return null;
    }
}
