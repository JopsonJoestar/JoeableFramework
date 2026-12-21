package com.joeableframework.admin.modules.designer.controller;

import com.joeableframework.admin.modules.basedata.domain.dto.result.SysFileUploadResult;
import com.joeableframework.admin.modules.designer.domain.dto.*;
import com.joeableframework.admin.modules.designer.domain.dto.param.SysReportPageQuery;
import com.joeableframework.admin.modules.designer.domain.dto.record.ExpandedReport;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportCommands;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportDatasetCommands;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportFontInfo;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPrintPackage;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPrintRequest;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportRuntime;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportTemplateCommands;
import com.joeableframework.admin.modules.designer.domain.dto.record.SysReportRow;
import com.joeableframework.admin.modules.designer.domain.model.*;
import com.joeableframework.admin.modules.designer.dto.record.Inspection;
import com.joeableframework.admin.modules.designer.dto.record.Provider;
import com.joeableframework.admin.modules.designer.facade.*;
import com.joeableframework.admin.modules.designer.engine.ReportValidationException;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportDraftPreviewResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.security.annotation.HasAnyPermission;
import com.joeableframework.security.annotation.HasPermission;
import com.joeableframework.security.annotation.IsAuthenticated;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("designer/sys-report")
@Tag(name = "设计中心 · 报表中心")
public class SysReportController {
    private final ISysReportFacade facade;
    private final ISysReportTemplateFacade templates;
    private final ISysReportRuntimeFacade runtime;
    private final ISysReportOutputFacade output;

    @ExceptionHandler(ReportValidationException.class)
    public ResponseEntity<R<ReportValidationException.Issue>> validationFailure(ReportValidationException exception) {
        var result = R.<ReportValidationException.Issue>fail(exception.getResultCode(), exception.getMessage());
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "private, no-store").body(result.setData(exception.issue()));
    }

    @PostMapping("preview-draft")
    @HasPermission("Admin:Designer:SysReport:Preview")
    public ResponseEntity<R<ReportDraftPreviewResult>> doPreviewDraft(@RequestBody @Valid ReportDraftPreviewParam command) {
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "private, no-store").body(R.ok(runtime.doPreviewDraft(command)));
    }

    @GetMapping("page")
    @HasPermission("Admin:Designer:SysReport:Page")
    public R<PageResult<SysReportRow>> doPageGrid(@Valid @ModelAttribute SysReportPageQuery query) { return R.ok(facade.doPageGrid(query)); }

    @GetMapping("get-by-id")
    @HasAnyPermission({"Admin:Designer:SysReport:Page", "Admin:Designer:SysReport:Design", "Admin:Designer:SysReport:Preview", "Admin:Designer:SysReport:ExportPdf", "Admin:Designer:SysReport:Print"})
    public R<ReportDefinition> doGetById(@RequestParam("sysReportId") String sysReportId) { return R.ok(facade.doGetById(sysReportId)); }

    @PostMapping("save")
    @HasAnyPermission({"Admin:Designer:SysReport:Create", "Admin:Designer:SysReport:Design"})
    public R<ReportDefinition> doSave(@RequestBody ReportDefinition definition) { return R.ok(facade.doSave(definition)); }

    @PostMapping("save-as")
    @HasPermission("Admin:Designer:SysReport:Design")
    public R<ReportDefinition> doSaveAs(@RequestBody ReportDefinition definition) {
        return R.ok(templates.doSaveAs(definition));
    }

    @PostMapping("copy")
    @HasPermission("Admin:Designer:SysReport:Create")
    public R<ReportDefinition> doCopy(@RequestBody @Valid ReportCommands.Copy command) { return R.ok(templates.doCopy(command)); }

    @PostMapping("template-package/export")
    @HasPermission("Admin:Designer:SysReport:Design")
    public ResponseEntity<byte[]> doExportPackage(@RequestParam("sysReportId") String sysReportId) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/zip"))
            .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename("报表模板.zip",StandardCharsets.UTF_8).build().toString())
            .header(HttpHeaders.CACHE_CONTROL,"no-store").body(templates.doExportPackage(sysReportId));
    }
    @PostMapping(value="template-package/inspect",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @HasPermission("Admin:Designer:SysReport:Create")
    public R<Inspection> doInspectPackage(@RequestPart("file") MultipartFile file) {
        return R.ok(templates.doInspectPackage(file));
    }
    @PostMapping(value="template-package/import",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @HasPermission("Admin:Designer:SysReport:Create")
    public R<ReportDefinition> doImportPackage(@RequestPart("file") MultipartFile file,@RequestParam("reportCode") String reportCode,@RequestParam("reportName") String reportName) {
        return R.ok(templates.doImportPackage(file,reportCode,reportName));
    }

    @GetMapping("standard-templates")
    @HasPermission("Admin:Designer:SysReport:Create")
    public ResponseEntity<R<List<ReportTemplateCommands.Choice>>> doStandardTemplates() {
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "private, no-store").body(R.ok(templates.doStandardTemplates()));
    }

    @PostMapping("standard-templates/inspect")
    @HasPermission("Admin:Designer:SysReport:Create")
    public R<ReportTemplateCommands.Inspection> doInspectStandardTemplate(@RequestBody @Valid ReportTemplateCommands.Inspect command) {
        return R.ok(templates.doInspectStandardTemplate(command));
    }

    @PostMapping("standard-templates/import")
    @HasPermission("Admin:Designer:SysReport:Create")
    public R<ReportDefinition> doImportStandardTemplate(@RequestBody @Valid ReportTemplateCommands.Import command) {
        return R.ok(templates.doImportStandardTemplate(command));
    }

    @PostMapping("delete-by-id")
    @HasPermission("Admin:Designer:SysReport:DeleteById")
    public R<Void> doDelete(@RequestBody @Valid ReportCommands.Delete command) { facade.doDelete(command); return R.ok(); }

    @PostMapping("enabled")
    @HasPermission("Admin:Designer:SysReport:Enabled")
    public R<Void> doSetState(@RequestBody @Valid ReportCommands.State command) { facade.doSetState(command); return R.ok(); }

    @GetMapping("providers")
    @HasAnyPermission({"Admin:Designer:SysReport:Create", "Admin:Designer:SysReport:Design"})
    public R<List<Provider>> doProviders() { return R.ok(runtime.doProviders()); }

    @GetMapping("external-auth-references")
    @HasAnyPermission({"Admin:Designer:SysReport:Create", "Admin:Designer:SysReport:Design"})
    public ResponseEntity<R<List<ReportDatasetCommands.AuthReference>>> doExternalAuthReferences() {
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "private, no-store").body(R.ok(runtime.doExternalAuthReferences()));
    }

    @PostMapping("dataset-api-parse")
    @HasAnyPermission({"Admin:Designer:SysReport:Create", "Admin:Designer:SysReport:Design"})
    public ResponseEntity<R<ReportDatasetCommands.Description>> doDatasetApiParse(@RequestBody @Valid ReportDatasetCommands.Preview command) {
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "private, no-store").body(R.ok(runtime.doDatasetApiParse(command)));
    }

    @PostMapping("dataset-describe")
    @HasAnyPermission({"Admin:Designer:SysReport:Create", "Admin:Designer:SysReport:Design"})
    public ResponseEntity<R<ReportDatasetCommands.Description>> doDatasetDescribe(@RequestBody @Valid ReportDatasetCommands.Describe command) {
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "private, no-store").body(R.ok(runtime.doDatasetDescribe(command)));
    }

    @PostMapping("dataset-preview")
    @HasAnyPermission({"Admin:Designer:SysReport:Create", "Admin:Designer:SysReport:Design"})
    public ResponseEntity<R<ReportDatasetCommands.Result>> doDatasetPreview(@RequestBody @Valid ReportDatasetCommands.Preview command) {
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "private, no-store").body(R.ok(runtime.doDatasetPreview(command)));
    }

    @PostMapping("run")
    @HasPermission("Admin:Designer:SysReport:Preview")
    public R<ExpandedReport> doRun(@RequestBody @Valid ReportRunParam command) { return R.ok(runtime.doRun(command)); }

    @PostMapping("run-by-code")
    @IsAuthenticated
    public R<ReportRuntime.Receipt> doRunByCode(@RequestBody @Valid ReportRuntime.Run command) { return R.ok(runtime.doRunByCode(command)); }

    @GetMapping("runtime-definition")
    @HasPermission("Admin:Designer:SysReport:Preview")
    public ResponseEntity<R<ReportRuntime.Definition>> doRuntimeDefinition(@RequestParam("reportCode") String reportCode) {
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "private, no-store").body(R.ok(runtime.doRuntimeDefinition(reportCode)));
    }

    // 业务入口仅凭运行标识进入快照检查。实际授权在 Facade 取得归属匹配的快照后逐动作判定。
    @GetMapping("run-result")
    @IsAuthenticated
    public ResponseEntity<R<ReportRuntime.Result>> doRunResult(@RequestParam("runId") String runId) {
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "private, no-store").body(R.ok(runtime.doRunResult(runId)));
    }

    @PostMapping("export-pdf")
    @IsAuthenticated
    public ResponseEntity<byte[]> doExportPdf(@RequestBody PageLayout layout) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("报表.pdf", StandardCharsets.UTF_8).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store").body(output.doExportPdf(layout));
    }

    @PostMapping("print")
    @IsAuthenticated
    public R<Void> doPrint(@RequestBody PageLayout layout) { output.doAuthorizePrint(layout); return R.ok(); }

    @PostMapping("print-available")
    @IsAuthenticated
    public R<Boolean> doPrintAvailable(@RequestHeader(value = "Origin", required = false) String origin) {
        return R.ok(output.doPrintAvailable(origin));
    }

    @PostMapping("prepare-print")
    @IsAuthenticated
    public ResponseEntity<R<ReportPrintPackage>> doPreparePrint(@RequestBody ReportPrintRequest command,
                                                                @RequestHeader(value = "Origin", required = false) String origin) {
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store").body(R.ok(output.doPreparePrint(command, origin)));
    }

    @PostMapping("validate-expression")
    @HasAnyPermission({"Admin:Designer:SysReport:Create", "Admin:Designer:SysReport:Design"})
    public R<Void> doValidateExpression(@RequestBody @Valid ReportCommands.Expression command) {
        runtime.doValidateExpression(command.expression()); return R.ok();
    }

    @PostMapping("interaction")
    @HasPermission("Admin:Designer:SysReport:Preview")
    public R<ReportCommands.Target> doInteraction(@RequestBody @Valid ReportCommands.Interaction command) { return R.ok(runtime.doInteraction(command)); }

    @PostMapping("format-preview")
    @HasAnyPermission({"Admin:Designer:SysReport:Create", "Admin:Designer:SysReport:Design"})
    public R<String> doFormatPreview(@RequestBody @Valid ReportCommands.FormatPreview command) {
        return R.ok(runtime.doFormatPreview(command));
    }

    @PostMapping(value = "image/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @HasPermission("Admin:Designer:SysReport:Design")
    public R<SysFileUploadResult> doUploadImage(@RequestParam("sysReportId") String sysReportId, @RequestPart("file") MultipartFile file) {
        return R.ok(output.doUploadImage(sysReportId, file));
    }

    @GetMapping("image")
    @IsAuthenticated
    public ResponseEntity<byte[]> doImage(@RequestParam("sysReportId") String sysReportId, @RequestParam("fileId") String fileId, @RequestParam(value = "runId", required = false) String runId) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .body(output.doImage(sysReportId, fileId, runId));
    }

    @GetMapping("fonts")
    @IsAuthenticated
    public R<List<ReportFontInfo>> doFonts() {
        return R.ok(output.doFonts());
    }

    @GetMapping("font")
    @IsAuthenticated
    public ResponseEntity<byte[]> doFont(@RequestParam(value = "family", defaultValue = "Noto Sans SC") String family,
                                       @RequestParam(value = "bold", defaultValue = "false") boolean bold,
                                       @RequestParam(value = "italic", defaultValue = "false") boolean italic,
                                       @RequestParam(value = "version", required = false) String version) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=86400").body(output.doFont(family, bold, italic, version));
    }
}
