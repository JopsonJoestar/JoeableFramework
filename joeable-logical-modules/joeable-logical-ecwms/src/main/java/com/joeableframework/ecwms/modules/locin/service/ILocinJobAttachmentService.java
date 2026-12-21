package com.joeableframework.ecwms.modules.locin.service;

import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobAttachment;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface ILocinJobAttachmentService extends ICrudService<LocinJobAttachment> {

    List<LocinJobAttachment> listByJobId(String jobId);

    boolean existsBySysFileId(String sysFileId);
}
