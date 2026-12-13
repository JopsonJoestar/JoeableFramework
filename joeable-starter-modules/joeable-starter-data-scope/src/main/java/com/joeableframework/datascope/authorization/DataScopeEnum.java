package com.joeableframework.datascope.authorization;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Arrays;
import java.util.Optional;

public enum DataScopeEnum {

    SELF("1", "仅本人"),
    DEPARTMENT("2", "仅部门"),
    SUBTREE("3", "部门及下级"),
    ALL("9", "全部数据权限");

    @EnumValue
    private final String dataScopeCode;
    private final String label;

    DataScopeEnum(String dataScopeCode, String label) {
        this.dataScopeCode = dataScopeCode;
        this.label = label;
    }

    @JsonValue
    public String getValue() {
        return dataScopeCode;
    }

    public String getLabel() {
        return label;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static DataScopeEnum fromJson(Object value) {
        if (value instanceof String code) {
            return fromValue(code).orElseThrow(() -> new IllegalArgumentException("未知数据范围"));
        }
        throw new IllegalArgumentException("数据范围必须使用字符串编码");
    }

    public static Optional<DataScopeEnum> fromValue(String dataScopeCode) {
        return Arrays.stream(values()).filter(scope -> scope.dataScopeCode.equals(dataScopeCode)).findFirst();
    }
}
