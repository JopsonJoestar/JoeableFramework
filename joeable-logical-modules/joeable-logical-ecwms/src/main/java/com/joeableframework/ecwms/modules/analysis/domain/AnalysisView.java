package com.joeableframework.ecwms.modules.analysis.domain;

/** 统计视图由接口确定，禁止从请求切换到其他授权范围。 */
public enum AnalysisView {
    WORKSPACE_OVERVIEW,
    WORKSPACE_PENDING,
    WORKSPACE_ALERTS,
    WORKSPACE_TREND,
    OPERATION_OVERVIEW,
    OPERATION_TREND,
    OPERATION_PAGE,
    STOCK_OVERVIEW,
    STOCK_TREND,
    STOCK_TURNOVER,
    STOCK_AGING,
    STOCK_EXPIRY,
    BIN_OVERVIEW,
    BIN_PAGE,
    BIN_DETAILS,
    COST_OVERVIEW,
    COST_TREND,
    COST_PAGE
}
