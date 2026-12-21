package com.joeableframework.ecwms.modules.locin.service;

import jakarta.servlet.http.HttpServletResponse;
import lombok.Value;

import java.io.IOException;
import java.util.Collection;
import java.util.Map;

/** 由 Website 装配文件服务，新增附件必须为当前用户上传。 */
public interface LocinFiles {

    Map<String, Metadata> lockUploads(Collection<String> ids);

    void download(String sysFileId, HttpServletResponse response) throws IOException;

    @Value
    class Metadata {
        String fileName;
        String contentType;
        Long fileSize;
    }
}
