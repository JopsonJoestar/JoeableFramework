package com.joeableframework.core.enums;

import cn.hutool.core.lang.Assert;
import cn.hutool.core.util.EnumUtil;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.joeableframework.core.annotation.SysDict;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@SysDict(code = "IMPORT_STATUS", label = "导入状态")
public enum ImportStatusEnum implements IBaseEnum<String> {

    CREATE("CREATE", "新增", "green"),
    UPDATE("UPDATE", "更新", "blue"),
    SKIP("SKIP", "跳过", null),
    CONFLICT("CONFLICT", "冲突", "red"),
    RESTRICTED("RESTRICTED", "受限", "orange");

    @JsonValue
    private final String code;
    private final String label;
    private final String color;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ImportStatusEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(ImportStatusEnum.class, ImportStatusEnum::getCode, code), "未知导入状态");
    }
}
