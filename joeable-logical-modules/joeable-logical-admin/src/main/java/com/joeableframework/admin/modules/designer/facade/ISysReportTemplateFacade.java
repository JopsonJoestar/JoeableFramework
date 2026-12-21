package com.joeableframework.admin.modules.designer.facade;

import com.joeableframework.admin.modules.designer.domain.dto.*;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportCommands;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportTemplateCommands;
import com.joeableframework.admin.modules.designer.domain.model.*;
import com.joeableframework.admin.modules.designer.dto.record.Inspection;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface ISysReportTemplateFacade {
    byte[] doExportPackage(String sysReportId);
    Inspection doInspectPackage(MultipartFile file);
    ReportDefinition doImportPackage(MultipartFile file,String reportCode,String reportName);
    List<ReportTemplateCommands.Choice> doStandardTemplates();
    ReportTemplateCommands.Inspection doInspectStandardTemplate(ReportTemplateCommands.Inspect command);
    ReportDefinition doImportStandardTemplate(ReportTemplateCommands.Import command);
    ReportDefinition doSaveAs(ReportDefinition input);
    ReportDefinition doCopy(ReportCommands.Copy command);
}
