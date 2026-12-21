package com.joeableframework.admin.modules.designer.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

import com.joeableframework.core.domain.page.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class SysReportPageQuery extends PageQuery {
    private String reportCode;
    private String reportName;
    private Boolean disabled;
    @Schema(description = "创建时间(开始)")
    private LocalDateTime createTimeBegin;

    @Schema(description = "创建时间(结束，包含该秒)")
    private LocalDateTime createTimeEnd;
}
