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
@SysDict(code = "VEHICLE_TYPE", label = "车辆类型")
public enum VehicleTypeEnum implements IBaseEnum<String> {

    GENERAL("GENERAL", "普通货车"),
    CONTAINER("CONTAINER", "集装箱运输车"),
    REFRIGERATED("REFRIGERATED", "冷藏车"),
    SPECIAL("SPECIAL", "其他专用货车");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static VehicleTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(VehicleTypeEnum.class, VehicleTypeEnum::getCode, code),
                "未知车辆类型");
    }
}
