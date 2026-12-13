package com.joeableframework.admin.common.validation;

import com.joeableframework.admin.common.constant.AdminConstant;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.jspecify.annotations.Nullable;

import java.nio.charset.StandardCharsets;

public class PasswordValidator implements ConstraintValidator<Password, String> {

    @Override
    public boolean isValid(@Nullable String password, ConstraintValidatorContext context) {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= AdminConstant.PASSWORD_MAX_BYTES;
    }
}
