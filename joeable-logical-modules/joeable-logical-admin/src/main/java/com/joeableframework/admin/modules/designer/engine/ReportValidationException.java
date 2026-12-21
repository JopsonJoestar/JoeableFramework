package com.joeableframework.admin.modules.designer.engine;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.Cell;

public final class ReportValidationException extends BusinessException {
    public record Issue(String code, String message, String sheetId, Integer row, Integer column,
                        String section, String field, String datasetId, String objectId) {}

    private final Issue issue;

    ReportValidationException(BusinessException cause, String section, String sheetId, Cell cell, String datasetId) {
        this(cause,section,sheetId,cell,datasetId,null,null);
    }

    public ReportValidationException(BusinessException cause, String section, String sheetId, Cell cell,
                                     String datasetId, String field, String objectId) {
        super(cause.getResultCode(), cause.getMessage());
        initCause(cause);
        String key = section + (field == null ? "" : "_" + field);
        issue = new Issue("REPORT_" + key.toUpperCase(java.util.Locale.ROOT) + "_INVALID", cause.getMessage(),
                sheetId, cell == null ? null : cell.getRow(), cell == null ? null : cell.getColumn(),
                section, field, datasetId, objectId);
    }

    public Issue issue() { return issue; }
}
