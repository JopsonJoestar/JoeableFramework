package com.joeableframework.ecwms.modules.locout.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobAttachment;
import com.joeableframework.ecwms.modules.locout.mapper.LocoutJobAttachmentMapper;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobAttachmentService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LocoutJobAttachmentService extends CrudService<LocoutJobAttachmentMapper, LocoutJobAttachment> implements ILocoutJobAttachmentService {

    @Override
    public List<LocoutJobAttachment> listByJobId(String jobId) {
        return list(Wrappers.<LocoutJobAttachment>lambdaQuery()
                .eq(LocoutJobAttachment::getLocoutJobId, jobId).orderByAsc(LocoutJobAttachment::getCreateTime));
    }
}
