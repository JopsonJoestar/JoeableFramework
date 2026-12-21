package com.joeableframework.admin.modules.designer.data;

import lombok.Value;

/** 接入应用注册内置模板及允许从业务入口调用的唯一数据源。 */
@Value
public class ReportBuiltinTemplate {
    String reportCode;
    String reportName;
    String packageFile;
    String providerCode;
}
