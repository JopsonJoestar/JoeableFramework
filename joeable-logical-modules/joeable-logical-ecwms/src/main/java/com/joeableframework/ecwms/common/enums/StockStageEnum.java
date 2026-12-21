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
@SysDict(code = "STOCK_STAGE", label = "库存存放状态")
public enum StockStageEnum implements IBaseEnum<String> {

    RECEIVING("RECEIVING", "待上架"),
    STORED("STORED", "已上架"),
    REVIEW("REVIEW", "待复核或装车");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static StockStageEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(StockStageEnum.class, StockStageEnum::getCode, code),
                "未知库存存放状态");
    }
}
