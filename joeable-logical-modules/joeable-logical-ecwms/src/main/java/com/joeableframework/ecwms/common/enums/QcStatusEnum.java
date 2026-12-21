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
@SysDict(code = "QC_STATUS", label = "质检状态")
public enum QcStatusEnum implements IBaseEnum<String> {

    NORMAL("NORMAL", "正品"),
    DEFECTIVE("DEFECTIVE", "残次品");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static QcStatusEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(QcStatusEnum.class, QcStatusEnum::getCode, code),
                "未知质检状态");
    }
}
