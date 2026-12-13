package com.joeableframework.admin.common.constant;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Getter
@Setter
@Validated
@ConfigurationProperties("joeable.admin.login")
public class AdminLoginProperties {

    private static final String DURATION_MESSAGE = "登录相关时长必须至少为一秒";

    @NotNull
    @Positive
    private Integer failureThreshold = 5;

    @NotNull(message = DURATION_MESSAGE)
    @DurationMin(seconds = 1, message = DURATION_MESSAGE)
    private Duration failureWindow = Duration.ofMinutes(15);

    @NotNull(message = DURATION_MESSAGE)
    @DurationMin(seconds = 1, message = DURATION_MESSAGE)
    private Duration lockDuration = Duration.ofMinutes(30);

    @NotNull(message = DURATION_MESSAGE)
    @DurationMin(seconds = 1, message = DURATION_MESSAGE)
    private Duration ticketTtl = Duration.ofMinutes(5);

    @NotNull(message = DURATION_MESSAGE)
    @DurationMin(seconds = 1, message = DURATION_MESSAGE)
    private Duration sessionTtl = Duration.ofHours(8);
}
