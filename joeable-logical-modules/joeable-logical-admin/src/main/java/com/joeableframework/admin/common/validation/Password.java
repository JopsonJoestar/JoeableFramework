package com.joeableframework.admin.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.CodePointLength;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 设置密码时的约束。登录时仍允许校验已有的短密码。 */
@Documented
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@NotBlank(message = "密码不能为空")
@CodePointLength(min = 8, message = "密码至少需要8个字符")
@Constraint(validatedBy = PasswordValidator.class)
public @interface Password {

    String message() default "密码的 UTF-8 编码最多 72 字节";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
