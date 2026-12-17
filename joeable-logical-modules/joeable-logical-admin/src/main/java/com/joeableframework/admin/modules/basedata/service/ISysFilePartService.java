package com.joeableframework.admin.modules.basedata.service;

import com.joeableframework.admin.modules.basedata.domain.entity.SysFilePart;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Optional;

public interface ISysFilePartService extends ICrudService<SysFilePart> {

    Optional<SysFilePart> getPartForUpdate(String uploadId, Integer partNumber);

    void deleteByUploadId(String uploadId);
}
