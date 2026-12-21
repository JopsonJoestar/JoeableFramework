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
@SysDict(code = "LOAD_SELECTION", label = "装车挑选方式")
public enum LoadSelectionEnum implements IBaseEnum<String> {

    JOB("JOB", "按作业单"),
    REVIEW("REVIEW", "按复核明细");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static LoadSelectionEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(LoadSelectionEnum.class, LoadSelectionEnum::getCode, code),
                "未知装车挑选方式");
    }
}
