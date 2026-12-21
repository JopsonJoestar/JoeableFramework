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
@SysDict(code = "WARE_ZONE_TYPE", label = "库区类型")
public enum WareZoneTypeEnum implements IBaseEnum<String> {

    RECEIVING("RECEIVING", "收货区"),
    INSPECTION("INSPECTION", "质检区"),
    QUARANTINE("QUARANTINE", "隔离区"),
    STORAGE("STORAGE", "存储区"),
    PICKING("PICKING", "拣货区"),
    REVIEW("REVIEW", "复核区"),
    SHIPPING("SHIPPING", "发货区"),
    RETURN("RETURN", "退货区"),
    DEFECTIVE("DEFECTIVE", "不良品区"),
    STAGING("STAGING", "暂存区"),
    CROSSDOCK("CROSSDOCK", "越库区"),
    PACKING("PACKING", "包装区");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static WareZoneTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(WareZoneTypeEnum.class, WareZoneTypeEnum::getCode, code),
                "未知库区类型");
    }
}
