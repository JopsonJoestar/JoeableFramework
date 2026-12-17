package com.joeableframework.admin.common.validation;

import cn.hutool.core.util.EnumUtil;
import com.joeableframework.admin.common.enums.SysDictColorEnum;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.jspecify.annotations.Nullable;

import java.util.regex.Pattern;

public class DictColorValidator implements ConstraintValidator<DictColor, String> {

    private static final Pattern HEX_COLOR = Pattern.compile("#[0-9a-fA-F]{6}");

    public static boolean isSupported(@Nullable String color) {
        return color == null || HEX_COLOR.matcher(color).matches()
                || EnumUtil.getBy(SysDictColorEnum.class, SysDictColorEnum::getCode, color) != null;
    }

    @Override
    public boolean isValid(@Nullable String color, ConstraintValidatorContext context) {
        return isSupported(color);
    }
}
