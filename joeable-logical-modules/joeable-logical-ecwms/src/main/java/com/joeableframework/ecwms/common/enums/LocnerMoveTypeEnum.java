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
@SysDict(code = "LOCNER_MOVE_TYPE", label = "移仓类型")
public enum LocnerMoveTypeEnum implements IBaseEnum<String> {

    MANUAL("MANUAL", "人工移仓"),
    REPLENISHMENT("REPLENISHMENT", "拣选位补货"),
    CONSOLIDATION("CONSOLIDATION", "库存合并"),
    RELOCATION("RELOCATION", "库位优化"),
    QUARANTINE("QUARANTINE", "转入隔离区"),
    RELEASE("RELEASE", "移出隔离区"),
    OTHER("OTHER", "其他移仓");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static LocnerMoveTypeEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(LocnerMoveTypeEnum.class, LocnerMoveTypeEnum::getCode, code),
                "未知移仓类型");
    }
}
