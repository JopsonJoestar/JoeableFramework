package com.joeableframework.admin.common.constant;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Getter
@Setter
@Validated
@ConfigurationProperties("joeable.admin.login")
public class AdminLoginProperties {

    @NotNull
    @Positive
    private Integer failureThreshold = 5;

    private Duration failureWindow = Duration.ofMinutes(15);
    private Duration lockDuration = Duration.ofMinutes(30);
    private Duration ticketTtl = Duration.ofMinutes(5);
    private Duration sessionTtl = Duration.ofHours(8);

    @AssertTrue(message = "登录相关时长必须至少为一秒")
    public boolean isValidDurations() {
        return failureWindow != null && failureWindow.toSeconds() > 0
                && lockDuration != null && lockDuration.toSeconds() > 0
                && ticketTtl != null && ticketTtl.toSeconds() > 0
                && sessionTtl != null && sessionTtl.toSeconds() > 0;
    }
}
