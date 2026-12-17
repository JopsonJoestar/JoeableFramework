package com.joeableframework.admin.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DictColorValidator.class)
public @interface DictColor {

    String message() default "请选择内置颜色或输入 #RRGGBB 格式的颜色";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
