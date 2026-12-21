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
@SysDict(code = "LOCNER_FROZEN_TYPE", label = "冻结类型")
public enum LocnerFrozenTypeEnum implements IBaseEnum<String> {

    MANUAL("MANUAL", "人工冻结"),
    INSPECTION("INSPECTION", "质检冻结"),
    CUSTOMS("CUSTOMS", "海关/监管冻结"),
    DAMAGE("DAMAGE", "破损冻结"),
    EXPIRY("EXPIRY", "临期/过期冻结"),
    COUNT("COUNT", "盘点冻结"),
    DISPUTE("DISPUTE", "争议冻结"),
    OTHER("OTHER", "其他冻结");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static LocnerFrozenTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(LocnerFrozenTypeEnum.class, LocnerFrozenTypeEnum::getCode, code),
                "未知冻结类型");
    }
}
