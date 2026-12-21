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
@SysDict(code = "COST_BASIS", label = "计费依据")
public enum CostBasisEnum implements IBaseEnum<String> {

    PIECE("PIECE", "件数"),
    QUANTITY("QUANTITY", "数量"),
    NET("NET", "净重"),
    GROSS("GROSS", "毛重"),
    VOLUME("VOLUME", "体积"),
    PALLET("PALLET", "托盘数"),
    CONTAINER("CONTAINER", "柜数"),
    ORDER("ORDER", "单票数（按作业单）"),
    JOB("JOB", "作业单数"),
    FIXED("FIXED", "固定金额");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CostBasisEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(CostBasisEnum.class, CostBasisEnum::getCode, code),
                "未知计费依据");
    }
}
