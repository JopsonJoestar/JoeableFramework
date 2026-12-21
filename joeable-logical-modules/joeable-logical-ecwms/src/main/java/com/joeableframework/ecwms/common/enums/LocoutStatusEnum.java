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
@SysDict(code = "LOCOUT_STATUS", label = "出库状态")
public enum LocoutStatusEnum implements IBaseEnum<Integer> {

    VOID(-100, "作废"),
    DRAFT(0, "暂存"),
    AUDITED(10, "已审核"),
    ALLOCATING(15, "部分分配"),
    ALLOCATED(20, "分配完成"),
    PICKING(25, "部分拣货"),
    PICKED(30, "拣货完成"),
    REVIEWING(45, "部分复核"),
    REVIEWED(50, "复核完成"),
    LOADING(65, "部分装车"),
    LOADED(70, "装车完成");

    @EnumValue
    @JsonValue
    private final Integer code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static LocoutStatusEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(LocoutStatusEnum.class, LocoutStatusEnum::getCode, code),
                "未知出库状态");
    }
}
