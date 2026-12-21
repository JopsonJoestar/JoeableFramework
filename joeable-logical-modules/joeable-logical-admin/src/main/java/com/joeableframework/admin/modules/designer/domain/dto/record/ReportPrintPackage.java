package com.joeableframework.admin.modules.designer.domain.dto.record;

import java.util.List;

public record ReportPrintPackage(String payload, String signature, String pdfBase64) {
    public record Manifest(int protocolVersion, String requestId, String clientId, String origin,
                           String userId, String reportId, String runId, String pdfSha256,
                           int pdfLength, List<Page> pages, List<ReportPrintRequest.Binding> bindings,
                           long issuedAt, long expiresAt, String keyId, String reprintOf) { }
    public record Page(String sheetId, double width, double height) { }
}
