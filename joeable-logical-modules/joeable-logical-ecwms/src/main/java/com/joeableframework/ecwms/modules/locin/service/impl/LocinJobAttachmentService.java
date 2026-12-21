package com.joeableframework.ecwms.modules.locin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobAttachment;
import com.joeableframework.ecwms.modules.locin.mapper.LocinJobAttachmentMapper;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobAttachmentService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LocinJobAttachmentService extends CrudService<LocinJobAttachmentMapper, LocinJobAttachment> implements ILocinJobAttachmentService {

    @Override
    public List<LocinJobAttachment> listByJobId(String jobId) {
        return list(Wrappers.<LocinJobAttachment>lambdaQuery()
                .eq(LocinJobAttachment::getLocinJobId, jobId).orderByAsc(LocinJobAttachment::getCreateTime));
    }

    @Override
    public boolean existsBySysFileId(String sysFileId) {
        return exists(Wrappers.<LocinJobAttachment>lambdaQuery()
                .eq(LocinJobAttachment::getSysFileId, sysFileId));
    }
}
