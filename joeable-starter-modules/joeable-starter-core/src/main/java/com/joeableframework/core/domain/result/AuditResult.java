package com.joeableframework.core.domain.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "审计信息")
public abstract class AuditResult {

    @Schema(description = "创建人 ID")
    private String createId;

    @Schema(description = "创建人姓名")
    private String createName;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新人 ID")
    private String updateId;

    @Schema(description = "更新人姓名")
    private String updateName;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
