package com.joeableframework.admin.common.enums;

import cn.hutool.core.lang.Assert;
import cn.hutool.core.util.EnumUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.joeableframework.core.enums.IBaseEnum;
import lombok.Getter;

@Getter
public enum SysResTreeEnum implements IBaseEnum<String> {

    SYS_RES_WEB_TREE("SYS_RES_WEB_TREE", "网页后台"),
    SYS_RES_PDA_TREE("SYS_RES_PDA_TREE", "手持终端");

    @JsonValue
    private final String code;
    private final String label;
    private final String id;

    SysResTreeEnum(String code, String label) {
        this.code = code;
        this.label = label;
        this.id = DigestUtil.md5Hex(code);
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static SysResTreeEnum fromCode(String code) {
        return Assert.notNull(EnumUtil.getBy(SysResTreeEnum.class, SysResTreeEnum::getCode, code), "未知资源树编码");
    }
}
