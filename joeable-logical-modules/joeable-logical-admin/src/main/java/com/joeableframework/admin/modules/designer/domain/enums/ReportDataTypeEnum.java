package com.joeableframework.admin.modules.designer.domain.enums;

import com.joeableframework.core.annotation.SysDict;
import com.joeableframework.core.enums.IBaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@SysDict(code = "REPORT_DATA_TYPE", label = "报表数据类型")
public enum ReportDataTypeEnum implements IBaseEnum<String> {
    STRING("文本"), INTEGER("整数"), DECIMAL("小数"), BOOLEAN("布尔值"), DATE("日期"),
    DATETIME("日期时间"), STRING_ARRAY("文本数组"), DECIMAL_ARRAY("小数数组");

    private final String label;

    @Override
    public String getCode() {
        return name();
    }
}
