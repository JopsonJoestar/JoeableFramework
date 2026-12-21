package com.joeableframework.admin.modules.designer.domain.dto.record;

import java.time.LocalDateTime;

public record SysReportRow(String sysReportId, String reportCode, String reportName, String reportDesc,
                           String thumbnailFileId, boolean disabled, int schemaVersion, long version,
                           LocalDateTime createTime, LocalDateTime updateTime) {}
