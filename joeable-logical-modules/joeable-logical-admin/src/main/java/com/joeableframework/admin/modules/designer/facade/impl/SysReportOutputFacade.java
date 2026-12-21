package com.joeableframework.admin.modules.designer.facade.impl;

import com.joeableframework.admin.modules.basedata.domain.dto.result.SysFileUploadResult;
import com.joeableframework.admin.modules.designer.application.ReportFiles;
import com.joeableframework.admin.modules.designer.application.ReportFonts;
import com.joeableframework.admin.modules.designer.application.ReportRunner;
import com.joeableframework.admin.modules.designer.application.ReportPrintPackages;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportFontInfo;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPrintPackage;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPrintRequest;
import com.joeableframework.admin.modules.designer.dto.record.Snapshot;
import com.joeableframework.security.util.SecurityUtil;
import com.joeableframework.admin.modules.designer.convert.*;
import com.joeableframework.admin.modules.designer.domain.dto.*;
import com.joeableframework.admin.modules.designer.domain.entity.*;
import com.joeableframework.admin.modules.designer.domain.model.*;
import com.joeableframework.admin.modules.designer.engine.*;
import com.joeableframework.admin.modules.designer.export.ReportPdfExporter;
import com.joeableframework.admin.modules.designer.facade.ISysReportOutputFacade;
import com.joeableframework.admin.modules.designer.service.*;
import com.joeableframework.admin.modules.designer.data.ReportDataProvider.Action;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;
import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

@Slf4j
@Service
@RequiredArgsConstructor
public class SysReportOutputFacade implements ISysReportOutputFacade {
    private final SysReportFacade facade;
    private final ReportRunner runner;
    private final ReportFiles files;
    private final ReportFonts fonts;
    private final ReportPdfExporter pdf;
    private final ReportPrintPackages printPackages;

    @Override public byte[] doExportPdf(PageLayout layout) {
        require(layout != null, "分页布局不能为空");
        Snapshot snapshot = runner.snapshot(layout.getRunId());
        runner.requireAction(snapshot, Action.EXPORT);
        require(!facade.requireReport(snapshot.report().sysReportId()).isDisabled(), "模板已停用，不能导出或打印");
        return pdf.export(snapshot, layout);
    }
    @Override public void doAuthorizePrint(PageLayout layout) {
        require(layout != null, "分页布局不能为空");
        Snapshot snapshot = runner.snapshot(layout.getRunId());
        runner.requireAction(snapshot, Action.PRINT);
        require(!facade.requireReport(snapshot.report().sysReportId()).isDisabled(), "模板已停用，不能打印");
        pdf.validate(snapshot, layout);
    }
    @Override public boolean doPrintAvailable(String origin) {
        return printPackages.available(origin);
    }

    @Override public ReportPrintPackage doPreparePrint(ReportPrintRequest request, String origin) {
        require(request != null && request.layout() != null, "打印请求及分页布局不能为空");
        var snapshot = runner.snapshot(request.layout().getRunId());
        runner.requireAction(snapshot, Action.PRINT);
        require(!facade.requireReport(snapshot.report().sysReportId()).isDisabled(), "模板已停用，不能打印");
        byte[] bytes = pdf.export(snapshot, request.layout());
        var result = printPackages.prepare(request, snapshot.report(), bytes, origin, SecurityUtil.requireLoginUser().getSysUserId());
        log.info("生成静默打印包 reportId={} runId={} requestId={} clientId={}", snapshot.report().sysReportId(), snapshot.report().runId(), request.requestId(), request.clientId());
        return result;
    }
    @Override public byte[] doImage(String reportId, String fileId, String runId) {
        if (runId == null) {
            runner.requireImageAccess(null);
            return files.read(facade.doGetById(reportId), fileId);
        }
        Snapshot snapshot = runner.snapshot(runId);
        runner.requireImageAccess(snapshot);
        require(Objects.equals(reportId, snapshot.report().sysReportId()), "图片运行归属无效");
        require(!facade.requireReport(reportId).isDisabled(), "模板已停用");
        require(files.ids(snapshot.definition()).contains(fileId), "图片未关联本次运行");
        return files.read(snapshot.definition(), fileId);
    }
    @Override public SysFileUploadResult doUploadImage(String reportId, MultipartFile file) {
        facade.requireReport(reportId); return files.upload(file);
    }
    @Override public List<ReportFontInfo> doFonts() { return fonts.catalog(); }
    @Override public byte[] doFont(String family, boolean bold, boolean italic, String version) { return fonts.bytes(family, bold, italic, version); }
}
