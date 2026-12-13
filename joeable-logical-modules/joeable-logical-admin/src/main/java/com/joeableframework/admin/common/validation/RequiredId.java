package com.joeableframework.admin.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
@NotBlank(message = "ID 不能为空")
@Size(max = 32, message = "ID 最多 32 个字符")
@Constraint(validatedBy = {})
public @interface RequiredId {

    String message() default "ID 不能为空且最多 32 个字符";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
