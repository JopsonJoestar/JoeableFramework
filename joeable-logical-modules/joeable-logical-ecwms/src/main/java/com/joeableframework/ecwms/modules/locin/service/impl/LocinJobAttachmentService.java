package com.joeableframework.ecwms.modules.locin.service.impl;

import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobAttachment;
import com.joeableframework.ecwms.modules.locin.mapper.LocinJobAttachmentMapper;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobAttachmentService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

@Service
public class LocinJobAttachmentService extends CrudService<LocinJobAttachmentMapper, LocinJobAttachment> implements ILocinJobAttachmentService {
}
