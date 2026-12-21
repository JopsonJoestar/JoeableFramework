package com.joeableframework.ecwms.modules.locout.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.locin.service.LocinFiles;
import com.joeableframework.ecwms.modules.locout.convert.LocoutJobAttachmentConvert;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutAttachmentParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutAttachmentRow;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobAttachment;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobAttachmentService;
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
class OutboundFiles {

    private final ILocoutJobAttachmentService locoutJobAttachmentService;
    private final LocoutJobAttachmentConvert locoutJobAttachmentConvert;
    private final LocinFiles files;

    private List<LocoutJobAttachment> entries(String jobId) {
        return locoutJobAttachmentService.list(Wrappers.<LocoutJobAttachment>lambdaQuery()
                .eq(LocoutJobAttachment::getLocoutJobId, jobId).orderByAsc(LocoutJobAttachment::getCreateTime));
    }

    List<LocoutAttachmentRow> list(String jobId) {
        return entries(jobId).stream().map(locoutJobAttachmentConvert::toRow).toList();
    }

    void download(String jobId, String attachmentId, HttpServletResponse response) throws IOException {
        var row = locoutJobAttachmentService.getOptById(attachmentId).filter(a -> jobId.equals(a.getLocoutJobId()))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        files.download(row.getSysFileId(), response);
    }

    /** 已有关联仅能修改分类，新增关联校验文件归属并锁定到事务结束。 */
    void store(String jobId, List<LocoutAttachmentParam> attachments) {
        var current = entries(jobId).stream()
                .collect(Collectors.toMap(LocoutJobAttachment::getSysFileId, Function.identity()));
        var ids = attachments.stream().map(LocoutAttachmentParam::getSysFileId).distinct().toList();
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
                    if (!locoutJobAttachmentService.updateById(existing)) {
                        throw new BusinessException(ResultCode.VERSION_CONFLICT);
                    }
                }
                continue;
            }
            var file = uploads.get(param.getSysFileId());
            if (file == null) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE);
            }
            var row = locoutJobAttachmentConvert.toEntity(jobId, param, file);
            if (!locoutJobAttachmentService.save(row)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
            }
        }
        if (!current.isEmpty() && !locoutJobAttachmentService.deleteByIds(current.values().stream()
                .map(LocoutJobAttachment::getLocoutJobAttachmentId).toList())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }
}
