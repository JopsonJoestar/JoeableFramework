package com.joeableframework.ecwms.modules.stock.domain;

public enum StockReport {
    INBOUND, OUTBOUND, SNAPSHOT, BALANCE, AGING, EXPIRY;

    public enum View { SUMMARY, DETAILS, TOTALS, DISTRIBUTION }
}
