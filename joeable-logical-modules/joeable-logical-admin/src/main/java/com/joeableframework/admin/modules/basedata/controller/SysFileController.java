package com.joeableframework.admin.modules.basedata.controller;

import com.joeableframework.admin.common.validation.RequiredId;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysFilePageQuery;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysFileRow;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysFileUploadResult;
import com.joeableframework.admin.modules.basedata.facade.ISysFileFacade;
import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.exception.InvalidArgumentException;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.security.annotation.HasPermission;
import com.joeableframework.security.annotation.IsAuthenticated;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/basedata/sys-file")
@RequiredArgsConstructor
public class SysFileController {

    private final ISysFileFacade sysFileFacade;

    @IsAuthenticated
    @PostMapping(RequestPathConstant.UPLOAD)
    @SysLog(value = "上传文件", module = "文件管理")
    public R<SysFileUploadResult> doUpload(@RequestParam("file") MultipartFile file) {
        return R.ok(sysFileFacade.doUpload(file));
    }

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Admin:BaseData:SysFile:Page")
    public R<PageResult<SysFileRow>> doPageGrid(@Valid @ModelAttribute SysFilePageQuery query) {
        if (query.getStartDate() != null && query.getEndDate() != null && query.getStartDate().isAfter(query.getEndDate())) {
            throw new InvalidArgumentException("startDate", "上传开始日期不能晚于结束日期");
        }
        return R.ok(sysFileFacade.doPageGrid(query));
    }

    @GetMapping("/thumbnail")
    @HasPermission("Admin:BaseData:SysFile:Preview")
    public void doThumbnail(@RequestParam("sysFileId") @RequiredId String sysFileId,
                            HttpServletResponse response) throws IOException {
        sysFileFacade.doThumbnail(sysFileId, response);
    }

    @GetMapping("/preview")
    @HasPermission("Admin:BaseData:SysFile:Preview")
    public void doPreview(@RequestParam("sysFileId") @RequiredId String sysFileId,
                          HttpServletResponse response) throws IOException {
        sysFileFacade.doPreview(sysFileId, response);
    }

    @GetMapping(RequestPathConstant.DOWNLOAD)
    @HasPermission("Admin:BaseData:SysFile:Download")
    public void doDownload(@RequestParam("sysFileId") @RequiredId String sysFileId,
                           HttpServletResponse response) throws IOException {
        sysFileFacade.doDownload(sysFileId, response);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Admin:BaseData:SysFile:DeleteById")
    @SysLog(value = "删除文件", module = "文件管理")
    public R<Void> doDeleteById(@RequestParam("sysFileId") @RequiredId String sysFileId) {
        return sysFileFacade.doDeleteById(sysFileId);
    }
}
