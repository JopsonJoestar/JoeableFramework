package com.joeableframework.ecwms.modules.locout.service;

import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobAttachment;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface ILocoutJobAttachmentService extends ICrudService<LocoutJobAttachment> {

    List<LocoutJobAttachment> listByJobId(String jobId);
}
