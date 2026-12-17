package com.joeableframework.admin.modules.basedata.facade.impl;

import com.joeableframework.admin.modules.basedata.convert.SysFileConvert;
import com.joeableframework.admin.modules.basedata.domain.entity.SysFile;
import com.joeableframework.admin.modules.basedata.domain.entity.SysFilePart;
import com.joeableframework.admin.modules.basedata.service.ISysFilePartService;
import com.joeableframework.admin.modules.basedata.service.ISysFileService;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.dromara.x.file.storage.core.FileInfo;
import org.dromara.x.file.storage.core.recorder.FileRecorder;
import org.dromara.x.file.storage.core.upload.FilePartInfo;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.util.Objects;

@Component
@RequiredArgsConstructor
public class SysFileRecorder implements FileRecorder {

    private final ISysFileService files;
    private final ISysFilePartService parts;
    private final SysFileConvert convert;
    private final JsonMapper json;

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public boolean save(FileInfo info) {
        // 锁定 URL 和上传 ID 的索引范围，包含尚未写入的键，直至事务结束。
        if (files.existsByUrlForUpdate(info.getUrl())
                || info.getUploadId() != null && files.existsUploadIdIncludingDeleted(info.getUploadId())) {
            return false;
        }
        SysFile entity = convert.toEntity(info, json);
        if (!files.save(entity)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        info.setId(entity.getSysFileId());
        return true;
    }

    @Override
    @Transactional
    public void update(FileInfo info) {
        SysFile current = files.getByUrl(info.getUrl(), true)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        if (!Objects.equals(current.getUploadId(), info.getUploadId())
                || info.getId() != null && !info.getId().equals(current.getSysFileId())) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT);
        }
        SysFile entity = convert.toEntity(info, json);
        entity.setSysFileId(current.getSysFileId());
        entity.setVersion(current.getVersion());
        if (!files.updateById(entity)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    @Override
    public FileInfo getByUrl(String url) {
        return files.getByUrl(url, false).map(file -> convert.toFileInfo(file, json)).orElse(null);
    }

    @Override
    @Transactional
    public boolean delete(String url) {
        return files.getByUrl(url, true).map(file -> files.deleteById(file.getSysFileId())).orElse(false);
    }

    @Override
    @Transactional
    public void saveFilePart(FilePartInfo info) {
        if (info.getPartNumber() == null || info.getPartNumber() < 1) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT);
        }
        // 先锁定上传记录，再校验状态并登记或更新分片。
        SysFile file = files.getUploadForUpdate(info.getUploadId())
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        if (!Integer.valueOf(1).equals(file.getUploadStatus()) || !Objects.equals(file.getPlatform(), info.getPlatform())) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE);
        }
        SysFilePart part = parts.getPartForUpdate(info.getUploadId(), info.getPartNumber()).orElseGet(SysFilePart::new);
        convert.toEntity(info, part, json);
        if (part.getSysFilePartId() == null ? !parts.save(part) : !parts.updateById(part)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        info.setId(part.getSysFilePartId());
    }

    @Override
    @Transactional
    public void deleteFilePartByUploadId(String uploadId) {
        parts.deleteByUploadId(uploadId);
    }
}
