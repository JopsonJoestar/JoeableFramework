package com.joeableframework.ecwms.modules.locin.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.locin.convert.LocinJobAttachmentConvert;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinAttachmentParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinAttachmentRow;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobAttachment;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobAttachmentService;
import com.joeableframework.ecwms.modules.locin.service.LocinFiles;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
class InboundFiles {

    private final ILocinJobAttachmentService locinJobAttachmentService;
    private final LocinJobAttachmentConvert locinJobAttachmentConvert;
    private final LocinFiles files;

    private List<LocinJobAttachment> entries(String jobId) {
        return locinJobAttachmentService.list(Wrappers.<LocinJobAttachment>lambdaQuery()
                .eq(LocinJobAttachment::getLocinJobId, jobId).orderByAsc(LocinJobAttachment::getCreateTime));
    }

    List<LocinAttachmentRow> list(String jobId) {
        return entries(jobId).stream().map(locinJobAttachmentConvert::toRow).toList();
    }

    void download(String jobId, String attachmentId, HttpServletResponse response) throws IOException {
        var row = locinJobAttachmentService.getOptById(attachmentId).filter(a -> jobId.equals(a.getLocinJobId()))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        files.download(row.getSysFileId(), response);
    }

    /** 已有关联仅能修改分类，新增关联校验文件归属并锁定到事务结束。 */
    void store(String jobId, List<LocinAttachmentParam> attachments) {
        var current = entries(jobId).stream()
                .collect(Collectors.toMap(LocinJobAttachment::getSysFileId, Function.identity()));
        var ids = attachments.stream().map(LocinAttachmentParam::getSysFileId).distinct().toList();
        if (ids.size() != attachments.size()) {
            throw new BusinessException(ResultCode.DUPLICATE_ITEM, "同一文件不能重复关联");
        }
        var added = ids.stream().filter(id -> !current.containsKey(id)).toList();
        var uploads = added.isEmpty() ? Map.<String, LocinFiles.Metadata>of() : files.lockUploads(added);
        for (var param : attachments) {
            var existing = current.remove(param.getSysFileId());
            if (existing != null) {
                if (existing.getAttachmentType() != param.getAttachmentType()) {
                    existing.setAttachmentType(param.getAttachmentType());
                    if (!locinJobAttachmentService.updateById(existing)) {
                        throw new BusinessException(ResultCode.VERSION_CONFLICT);
                    }
                }
                continue;
            }
            var file = uploads.get(param.getSysFileId());
            if (file == null) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE);
            }
            var row = locinJobAttachmentConvert.toEntity(jobId, param, file);
            if (!locinJobAttachmentService.save(row)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
            }
        }
        if (!current.isEmpty() && !locinJobAttachmentService.deleteByIds(current.values().stream()
                .map(LocinJobAttachment::getLocinJobAttachmentId).toList())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }
}
