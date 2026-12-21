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
@SysDict(code = "WARE_BIN_TYPE", label = "库位类型")
public enum WareBinTypeEnum implements IBaseEnum<String> {

    FLOOR("FLOOR", "地面堆存位"),
    PALLET("PALLET", "托盘货架位"),
    SHELF("SHELF", "层板货架位"),
    TOTE("TOTE", "料箱库位"),
    STACK("STACK", "堆垛架位");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static WareBinTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(WareBinTypeEnum.class, WareBinTypeEnum::getCode, code),
                "未知库位类型");
    }
}
