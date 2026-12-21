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
@SysDict(code = "LOCIN_STATUS", label = "入库状态")
public enum LocinStatusEnum implements IBaseEnum<Integer> {

    VOID(-100, "作废"),
    DRAFT(0, "暂存"),
    AUDITED(10, "已审核"),
    ASSIGNING(15, "部分任务"),
    ASSIGNED(20, "任务完成"),
    RECEIVING(35, "部分收货"),
    RECEIVED(40, "收货完成"),
    STORING(55, "部分上架"),
    STORED(60, "上架完成");

    @EnumValue
    @JsonValue
    private final Integer code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static LocinStatusEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(LocinStatusEnum.class, LocinStatusEnum::getCode, code),
                "未知入库状态");
    }
}
