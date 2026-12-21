package com.joeableframework.admin.modules.designer.facade;

import com.joeableframework.admin.modules.designer.domain.dto.*;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportFontInfo;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPrintPackage;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPrintRequest;
import com.joeableframework.admin.modules.designer.domain.model.*;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysFileUploadResult;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface ISysReportOutputFacade {
    byte[] doExportPdf(PageLayout layout);
    void doAuthorizePrint(PageLayout layout);
    boolean doPrintAvailable(String origin);
    ReportPrintPackage doPreparePrint(ReportPrintRequest request, String origin);
    byte[] doImage(String sysReportId, String fileId, String runId);
    SysFileUploadResult doUploadImage(String sysReportId, MultipartFile file);
    List<ReportFontInfo> doFonts();
    byte[] doFont(String family, boolean bold, boolean italic, String version);
}
