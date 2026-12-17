package com.joeableframework.admin.modules.logging.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "操作日志分页查询")
public class SysLogPageQuery extends PageQuery {

    @Size(max = 64)
    @Schema(description = "业务模块，模糊匹配")
    private String moduleName;

    @Size(max = 128)
    @Schema(description = "操作名称，模糊匹配")
    private String operationName;

    @Schema(description = "操作是否成功")
    private Boolean success;

    @Size(max = 128)
    @Schema(description = "业务对象标识")
    private String businessId;

    @Size(max = 64)
    @Schema(description = "链路 ID")
    private String traceId;

    @Schema(description = "操作开始时间下限，UTC，含")
    private LocalDateTime startTime;

    @Schema(description = "操作开始时间上限，UTC，不含")
    private LocalDateTime endTime;
}
