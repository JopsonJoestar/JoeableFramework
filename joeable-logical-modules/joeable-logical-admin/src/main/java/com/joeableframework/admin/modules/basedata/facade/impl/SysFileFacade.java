package com.joeableframework.admin.modules.basedata.facade.impl;

import cn.hutool.core.io.IORuntimeException;
import cn.hutool.core.util.StrUtil;
import com.joeableframework.admin.common.constant.AdminConstant;
import com.joeableframework.admin.modules.basedata.convert.SysFileConvert;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysFilePageQuery;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysFileRow;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysFileUploadResult;
import com.joeableframework.admin.modules.basedata.domain.entity.SysFile;
import com.joeableframework.admin.modules.basedata.facade.ISysFileFacade;
import com.joeableframework.admin.modules.basedata.file.SysFileUploadOptions;
import com.joeableframework.admin.modules.basedata.file.SysFileUploader;
import com.joeableframework.admin.modules.basedata.service.ISysFileService;
import com.joeableframework.admin.modules.basedata.service.SysFileReference;
import com.joeableframework.admin.modules.rights.convert.AdminNameContext;
import com.joeableframework.admin.modules.rights.facade.ISysUserAvatarFacade;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.security.util.SecurityUtil;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.x.file.storage.core.FileInfo;
import org.dromara.x.file.storage.core.FileStorageService;
import org.dromara.x.file.storage.core.exception.FileStorageRuntimeException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class SysFileFacade implements ISysFileFacade, ISysUserAvatarFacade {

    private final ISysFileService sysFileService;
    private final ISysUserService sysUserService;
    private final SysFileConvert sysFileConvert;
    private final JsonMapper json;
    private final FileStorageService storage;
    private final SysFileUploader sysFileUploader;
    private final List<SysFileReference> references;

    @Override
    public SysFileUploadResult doUpload(MultipartFile file) {
        return sysFileUploader.upload(file);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void validateReference(String sysFileId, SysFileUploadOptions options) {
        validateReferences(Collections.singleton(sysFileId), options);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void validateReferences(Collection<String> sysFileIds, SysFileUploadOptions options) {
        if (sysFileIds == null) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE);
        }
        var ids = new HashSet<>(sysFileIds);
        if (ids.isEmpty()) {
            return;
        }
        if (ids.stream().anyMatch(StrUtil::isBlank)) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE);
        }
        var files = sysFileService.listReferencesForUpdate(ids);
        if (files.size() != ids.size()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE);
        }
        for (SysFile file : files) {
            if ((file.getUploadId() != null || file.getUploadStatus() != null)
                    && !Integer.valueOf(2).equals(file.getUploadStatus())) {
                throw new BusinessException(ResultCode.UPLOAD_INCOMPLETE);
            }
            SysFileUploader.validateLimits(file.getFileSize(), file.getFileExt(), options);
        }
    }

    @Override
    public PageResult<SysFileRow> doPageGrid(SysFilePageQuery query) {
        var page = sysFileService.listPage(query);
        var ids = page.getItems().stream().map(SysFile::getCreateId).toList();
        var names = AdminNameContext.forUsers(sysUserService.listDisplayByIds(ids));
        return new PageResult<>(sysFileConvert.toRows(page.getItems(), names), page.getTotal());
    }

    @Override
    public void doGetAvatar(String sysUserId, Boolean thumbnail, HttpServletResponse response) throws IOException {
        // 头像仅按账号的当前关联解析，普通文件预览仍走文件管理权限。
        SysFile avatar = sysUserService.getAvatarFileIdById(sysUserId)
                .flatMap(sysFileService::getOptById)
                .filter(file -> sysUserId.equalsIgnoreCase(file.getCreateId())
                        && AdminConstant.AVATAR_PATH.equals(file.getFilePath())
                        && "png".equalsIgnoreCase(file.getFileExt())
                        && MediaType.IMAGE_PNG_VALUE.equalsIgnoreCase(file.getContentType())
                        && file.getUploadId() == null && file.getUploadStatus() == null)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        writeFile(avatar, response, thumbnail && avatar.getThFileName() != null ? Output.THUMBNAIL : Output.PREVIEW);
    }

    @Override
    public void doThumbnail(String sysFileId, HttpServletResponse response) throws IOException {
        SysFile file = requireManageableFile(sysFileId);
        if (file.getThFileName() == null) {
            throw new BusinessException(ResultCode.RESOURCE_NOT_FOUND);
        }
        writeFile(file, response, Output.THUMBNAIL);
    }

    @Override
    public void doPreview(String sysFileId, HttpServletResponse response) throws IOException {
        writeFile(requireManageableFile(sysFileId), response, Output.PREVIEW);
    }

    @Override
    public void doDownload(String sysFileId, HttpServletResponse response) throws IOException {
        writeFile(requireManageableFile(sysFileId), response, Output.DOWNLOAD);
    }

    private SysFile requireManageableFile(String sysFileId) {
        return sysFileService.getManageableFile(sysFileId, false)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
    }

    private enum Output { PREVIEW, DOWNLOAD, THUMBNAIL }

    @Override
    public void downloadReference(String sysFileId, HttpServletResponse response) throws IOException {
        var file = sysFileService.getOptById(sysFileId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        writeFile(file, response, Output.DOWNLOAD);
    }

    private void writeFile(SysFile file, HttpServletResponse response, Output output) throws IOException {
        boolean thumbnail = output == Output.THUMBNAIL;
        String mediaType = switch (output) {
            case PREVIEW -> previewType(file.getFileExt());
            case DOWNLOAD -> MediaType.APPLICATION_OCTET_STREAM_VALUE;
            case THUMBNAIL -> switch (StrUtil.nullToEmpty(file.getThContentType())) {
                case MediaType.IMAGE_JPEG_VALUE -> MediaType.IMAGE_JPEG_VALUE;
                case MediaType.IMAGE_PNG_VALUE -> MediaType.IMAGE_PNG_VALUE;
                default -> throw new BusinessException(ResultCode.UNSUPPORTED_FILE_TYPE);
            };
        };
        String name = StrUtil.blankToDefault(file.getOriginalFileName(), file.getSysFileId());
        if (thumbnail) {
            name = MediaType.IMAGE_PNG_VALUE.equals(mediaType) ? "thumbnail.png" : "thumbnail.jpg";
        }
        name = name.replaceAll("[\\p{Cntrl}/\\\\]", "_");
        var disposition = output == Output.DOWNLOAD ? ContentDisposition.attachment() : ContentDisposition.inline();
        FileInfo info = storageInfo(file);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, disposition.filename(name, StandardCharsets.UTF_8).build().toString());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "private, no-store");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setContentType(mediaType);
        Long size = thumbnail ? file.getThFileSize() : file.getFileSize();
        if (size != null) {
            response.setContentLengthLong(size);
        }
        try {
            (thumbnail ? storage.downloadTh(info) : storage.download(info)).outputStream(response.getOutputStream());
        } catch (RuntimeException error) {
            log.error("文件读取失败，文件 ID {}", file.getSysFileId(), error);
            if (response.isCommitted()) {
                throw new IOException("文件传输中断", error);
            }
            response.reset();
            throw new BusinessException(ResultCode.FILE_STORAGE_ERROR);
        }
    }

    private static String previewType(String ext) {
        return switch (StrUtil.nullToEmpty(ext).toLowerCase(Locale.ROOT)) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "gif" -> "image/gif";
            case "webp" -> "image/webp";
            case "bmp" -> "image/bmp";
            case "pdf" -> MediaType.APPLICATION_PDF_VALUE;
            case "txt", "csv" -> "text/plain;charset=UTF-8";
            default -> throw new BusinessException(ResultCode.UNSUPPORTED_FILE_TYPE);
        };
    }

    @Override
    public byte[] readReference(SysFile file) {
        var output = new java.io.ByteArrayOutputStream();
        storage.download(storageInfo(file)).outputStream(output);
        return output.toByteArray();
    }

    private FileInfo storageInfo(SysFile file) {
        if (StrUtil.hasBlank(file.getPlatform(), file.getFileUrl()) || invalidStorageName(file.getFileName())
                || file.getThFileName() != null && invalidStorageName(file.getThFileName())
                || hasParentSegment(file.getBasePath()) || hasParentSegment(file.getFilePath())) {
            throw new BusinessException(ResultCode.FILE_STORAGE_ERROR);
        }
        return sysFileConvert.toFileInfo(file, json);
    }

    // LocalPlus 会拼接目录和文件名。避免历史空文件名或目录段使删除操作指向目录。
    private static boolean invalidStorageName(String name) {
        return StrUtil.isBlank(name) || ".".equals(name) || "..".equals(name) || name.contains("/") || name.contains("\\");
    }

    private static boolean hasParentSegment(String path) {
        return path != null && ("/" + path.replace('\\', '/') + "/").contains("/../");
    }

    @Override
    @Transactional
    public R<Void> doDeleteById(String sysFileId) {
        SysFile file = sysFileService.getManageableFile(sysFileId, true).orElse(null);
        if (file == null) {
            return R.fail(ResultCode.RESOURCE_NOT_FOUND);
        }
        if (references.stream().anyMatch(reference -> reference.isReferenced(sysFileId))) {
            return R.fail(ResultCode.RESOURCE_CONFLICT, "文件已被业务资料引用，不能删除");
        }
        FileInfo info = storageInfo(file);
        if (AdminConstant.AVATAR_PATH.equals(file.getFilePath())) {
            sysUserService.clearAvatarByFileId(file.getSysFileId());
        }
        boolean deleted;
        try {
            deleted = storage.delete(info);
        } catch (BusinessException | PessimisticLockingFailureException error) {
            log.error("删除文件记录异常，请核对存储与数据库，文件 ID {}", sysFileId, error);
            throw error;
        } catch (DataAccessException error) {
            log.error("删除文件记录失败，请核对存储与数据库，文件 ID {}", sysFileId, error);
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        } catch (FileStorageRuntimeException | IORuntimeException | IllegalStateException error) {
            log.error("文件或记录删除失败，请核对存储与数据库，文件 ID {}", sysFileId, error);
            throw new BusinessException(ResultCode.FILE_STORAGE_ERROR);
        }
        if (!deleted) {
            log.error("文件或记录删除未成功，请核对存储与数据库，文件 ID {}", sysFileId);
            throw new BusinessException(ResultCode.FILE_STORAGE_ERROR);
        }
        String operatorId = SecurityUtil.requireLoginUser().getSysUserId();
        // 物理删除不能随数据库事务回滚，保留补偿核查依据。
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) {
                    log.info("文件删除成功，文件 ID {}，操作人 ID {}", file.getSysFileId(), operatorId);
                } else {
                    log.error("存储文件已删除，但数据库提交未确认，文件 ID {}，平台 {}，操作人 ID {}",
                            file.getSysFileId(), file.getPlatform(), operatorId);
                }
            }
        });
        return R.ok();
    }
}
