package com.joeableframework.ecwms.common.enums;

import cn.hutool.core.lang.Assert;
import cn.hutool.core.util.EnumUtil;
import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.joeableframework.core.annotation.SysDict;
import com.joeableframework.core.enums.IBaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@SysDict(code = "HANDLING_MODE", label = "装卸方式")
public enum HandlingModeEnum implements IBaseEnum<String> {

    CONTAINER("CONTAINER", "整柜作业"),
    BULK("BULK", "散货作业"),
    PALLET("PALLET", "托盘作业"),
    PIECE("PIECE", "件货作业"),
    OTHER("OTHER", "其他作业");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static HandlingModeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(HandlingModeEnum.class, HandlingModeEnum::getCode, code),
                "未知装卸方式");
    }
}
