package com.joeableframework.admin.common.enums;

import cn.hutool.core.lang.Assert;
import cn.hutool.core.util.EnumUtil;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.joeableframework.core.annotation.SysDict;
import com.joeableframework.core.enums.IBaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@SysDict(code = "SYS_RES_IMPORT_ACTION", label = "资源导入处理方式")
public enum SysResImportActionEnum implements IBaseEnum<String> {

    CREATE("CREATE", "新增", SysDictColorEnum.GREEN.getCode()),
    SKIP("SKIP", "跳过", null),
    CONFLICT("CONFLICT", "冲突", SysDictColorEnum.RED.getCode());

    @JsonValue
    private final String code;
    private final String label;
    private final String color;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static SysResImportActionEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(SysResImportActionEnum.class, SysResImportActionEnum::getCode, code), "未知资源导入处理方式");
    }
}
