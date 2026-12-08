package com.joeableframework.datascope.authorization;

import java.util.Arrays;
import java.util.Optional;

public enum DataScopeEnum {

    SELF("1", "仅本人"),
    DEPARTMENT("2", "仅部门"),
    SUBTREE("3", "部门及下级"),
    ALL("9", "全部数据权限");

    private final String dataScopeCode;
    private final String label;

    DataScopeEnum(String dataScopeCode, String label) {
        this.dataScopeCode = dataScopeCode;
        this.label = label;
    }

    public String getValue() {
        return dataScopeCode;
    }

    public String getLabel() {
        return label;
    }

    public static Optional<DataScopeEnum> fromValue(String dataScopeCode) {
        return Arrays.stream(values()).filter(scope -> scope.dataScopeCode.equals(dataScopeCode)).findFirst();
    }
}
