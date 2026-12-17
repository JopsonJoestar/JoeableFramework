package com.joeableframework.admin.modules.logging.domain.dto.param;

import com.joeableframework.admin.common.enums.LoginEventTypeEnum;
import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "登录日志分页查询")
public class SysLoginLogPageQuery extends PageQuery {

    @Size(max = 100)
    @Schema(description = "用户代码、用户名称模糊匹配或用户 ID 精确匹配")
    private String userKeyword;

    @Schema(description = "登录事件类型")
    private LoginEventTypeEnum eventType;

    @Size(max = 45)
    @Schema(description = "来源 IP")
    private String loginIp;

    @Size(max = 100)
    @Schema(description = "组织名称")
    private String sysOrgName;

    @Size(max = 100)
    @Schema(description = "角色名称")
    private String sysRoleName;

    @Size(max = 64)
    @Schema(description = "链路 ID")
    private String traceId;

    @Schema(description = "事件时间下限，UTC，含")
    private LocalDateTime startTime;

    @Schema(description = "事件时间上限，UTC，不含")
    private LocalDateTime endTime;
}
