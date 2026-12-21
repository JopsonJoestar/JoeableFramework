package com.joeableframework.admin.common.enums;

import com.joeableframework.core.annotation.SysDict;
import com.joeableframework.core.enums.IBaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@SysDict(code = SysDictColorEnum.DICT_CODE, label = "字典颜色")
public enum SysDictColorEnum implements IBaseEnum<String> {

    BLUE("blue", "蓝色"),
    GEEKBLUE("geekblue", "极客蓝"),
    CYAN("cyan", "青色"),
    GREEN("green", "绿色"),
    LIME("lime", "青柠"),
    YELLOW("yellow", "黄色"),
    GOLD("gold", "金色"),
    ORANGE("orange", "橙色"),
    VOLCANO("volcano", "火山色"),
    RED("red", "红色"),
    MAGENTA("magenta", "洋红色"),
    PURPLE("purple", "紫色");

    public static final String DICT_CODE = "SYS_DICT_COLOR";

    private final String code;
    private final String label;

    @Override
    public String getColor() {
        return code;
    }
}
