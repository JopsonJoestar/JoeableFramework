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
@SysDict(code = "LOCIN_ATTACHMENT", label = "入库附件类型")
public enum LocinAttachmentEnum implements IBaseEnum<String> {

    RECEIVING("RECEIVING", "收货照片"),
    PUTAWAY("PUTAWAY", "上架照片"),
    DOCUMENT("DOCUMENT", "单据"),
    OTHER("OTHER", "其他");

    @EnumValue
    @JsonValue
    private final String code;
    private final String label;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static LocinAttachmentEnum fromCode(Object code) {
        return Assert.notNull(EnumUtil.getBy(LocinAttachmentEnum.class, LocinAttachmentEnum::getCode, code),
                "未知入库附件类型");
    }
}
