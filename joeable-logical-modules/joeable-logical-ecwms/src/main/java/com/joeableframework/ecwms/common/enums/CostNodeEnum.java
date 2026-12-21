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
@SysDict(code = "COST_NODE", label = "计费业务节点")
public enum CostNodeEnum implements IBaseEnum<String> {

    UNSTUFFING("UNSTUFFING", "拆柜"),
    UNLOADING("UNLOADING", "卸货"),
    RECEIVING("RECEIVING", "收货"),
    TALLYING("TALLYING", "理货"),
    SORTING("SORTING", "分拣"),
    LABELING("LABELING", "贴标"),
    PALLETIZING("PALLETIZING", "码托"),
    DEPALLETIZING("DEPALLETIZING", "拆托"),
    WRAPPING("WRAPPING", "缠膜"),
    PUTAWAY("PUTAWAY", "上架"),
    REPLENISHMENT("REPLENISHMENT", "补货"),
    PICKING("PICKING", "拣货"),
    REVIEWING("REVIEWING", "复核"),
    PACKING("PACKING", "包装"),
    KITTING("KITTING", "组套"),
    STUFFING("STUFFING", "装柜"),
    LOADING("LOADING", "装车"),
    CROSSDOCK("CROSSDOCK", "越库搬运"),
    MOVING("MOVING", "移仓"),
    STORAGE("STORAGE", "仓储"),
    OTHER("OTHER", "其他操作");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CostNodeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(CostNodeEnum.class, CostNodeEnum::getCode, code),
                "未知计费业务节点");
    }
}
