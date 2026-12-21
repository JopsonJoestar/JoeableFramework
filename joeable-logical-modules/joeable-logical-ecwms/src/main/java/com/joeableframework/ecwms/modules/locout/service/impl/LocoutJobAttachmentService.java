package com.joeableframework.ecwms.modules.locout.service.impl;

import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobAttachment;
import com.joeableframework.ecwms.modules.locout.mapper.LocoutJobAttachmentMapper;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobAttachmentService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class LocoutJobAttachmentService extends CrudService<LocoutJobAttachmentMapper, LocoutJobAttachment> implements ILocoutJobAttachmentService {
}
