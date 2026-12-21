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
@SysDict(code = "LOCOUT_ATTACHMENT", label = "出库附件类型")
public enum LocoutAttachmentEnum implements IBaseEnum<String> {

    PICKING("PICKING", "拣货照片"),
    REVIEW("REVIEW", "复核照片"),
    LOADING("LOADING", "装车照片"),
    DOCUMENT("DOCUMENT", "单据"),
    OTHER("OTHER", "其他");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static LocoutAttachmentEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(LocoutAttachmentEnum.class, LocoutAttachmentEnum::getCode, code),
                "未知出库附件类型");
    }
}
