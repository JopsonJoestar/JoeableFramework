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
@SysDict(code = "JOB_MODE", label = "作业方式")
public enum JobModeEnum implements IBaseEnum<String> {

    MANUAL("MANUAL", "人工"),
    JACK("JACK", "托盘搬运车"),
    FORKLIFT("FORKLIFT", "叉车"),
    CRANE("CRANE", "吊机"),
    CONVEYOR("CONVEYOR", "输送线"),
    AUTOMATED("AUTOMATED", "自动化设备"),
    MIXED("MIXED", "混合作业");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static JobModeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(JobModeEnum.class, JobModeEnum::getCode, code),
                "未知作业方式");
    }
}
