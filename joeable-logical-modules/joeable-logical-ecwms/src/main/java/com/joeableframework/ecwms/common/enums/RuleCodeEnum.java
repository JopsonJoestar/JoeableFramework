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
@SysDict(code = "RULE_CODE", label = "作业规则项目")
public enum RuleCodeEnum implements IBaseEnum<String> {

    ZONE("ZONE", "指定库区"),
    FUNCTION("FUNCTION", "库区类型"),
    MODE("MODE", "库区属性"),
    BIN("BIN", "库位类型"),
    EMPTY("EMPTY", "仅允许空库位"),
    MIXING("MIXING", "禁止混放"),
    PRODUCT("PRODUCT", "优先同商品"),
    BATCH("BATCH", "优先同批次"),
    PACK("PACK", "优先同包装"),
    PRODUCTION("PRODUCTION", "生产日期"),
    VACANT("VACANT", "优先空库位"),
    CAPACITY("CAPACITY", "剩余容量"),
    SEQUENCE("SEQUENCE", "库位次序"),
    RECEIPT("RECEIPT", "收货时间"),
    EXPIRY("EXPIRY", "先到期先出"),
    PALLET("PALLET", "优先整托"),
    CARTON("CARTON", "优先整箱"),
    LOOSE("LOOSE", "优先拆零"),
    EXACT("EXACT", "精确匹配"),
    CONCENTRATE("CONCENTRATE", "减少跨库位拆分"),
    WINDOW("WINDOW", "订单时间窗口"),
    PLATFORM("PLATFORM", "业务平台"),
    TYPE("TYPE", "出库类型"),
    EXPRESS("EXPRESS", "快递公司"),
    CONSIGNEE("CONSIGNEE", "收货方"),
    VEHICLE("VEHICLE", "车辆"),
    CREATED("CREATED", "订单创建时间"),
    SENDING("SENDING", "预计发货时间"),
    DELIVERY("DELIVERY", "要求交货时间");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static RuleCodeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(RuleCodeEnum.class, RuleCodeEnum::getCode, code),
                "未知作业规则项目");
    }
}
