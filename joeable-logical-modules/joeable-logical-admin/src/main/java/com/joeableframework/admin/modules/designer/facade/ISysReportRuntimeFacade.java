package com.joeableframework.admin.modules.designer.facade;

import com.joeableframework.admin.modules.designer.domain.dto.ReportDraftPreviewParam;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportDraftPreviewResult;
import com.joeableframework.admin.modules.designer.domain.dto.*;
import com.joeableframework.admin.modules.designer.domain.dto.record.ExpandedReport;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportCommands;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportDatasetCommands;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportRuntime;
import com.joeableframework.admin.modules.designer.domain.model.*;
import com.joeableframework.admin.modules.designer.dto.record.Provider;
import java.util.List;

public interface ISysReportRuntimeFacade {
    ReportDraftPreviewResult doPreviewDraft(ReportDraftPreviewParam command);
    List<Provider> doProviders();
    List<ReportDatasetCommands.AuthReference> doExternalAuthReferences();
    ReportDatasetCommands.Description doDatasetApiParse(ReportDatasetCommands.Preview command);
    ReportDatasetCommands.Description doDatasetDescribe(ReportDatasetCommands.Describe command);
    ReportDatasetCommands.Result doDatasetPreview(ReportDatasetCommands.Preview command);
    ExpandedReport doRun(ReportRunParam command);
    ReportRuntime.Receipt doRunByCode(ReportRuntime.Run command);
    ReportRuntime.Definition doRuntimeDefinition(String reportCode);
    ReportRuntime.Result doRunResult(String runId);
    void doValidateExpression(String expression);
    String doFormatPreview(ReportCommands.FormatPreview command);
    ReportCommands.Target doInteraction(ReportCommands.Interaction command);
}
