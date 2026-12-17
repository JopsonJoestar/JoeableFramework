package com.joeableframework.admin.modules.basedata.file;

import cn.hutool.core.io.IORuntimeException;
import cn.hutool.core.io.file.FileNameUtil;
import cn.hutool.core.util.StrUtil;
import com.joeableframework.admin.modules.basedata.convert.SysFileConvert;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysFileUploadResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.x.file.storage.core.FileStorageService;
import org.dromara.x.file.storage.core.exception.FileStorageRuntimeException;
import org.dromara.x.file.storage.core.upload.UploadPretreatment;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.InputStreamSource;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
@Transactional(isolation = Isolation.SERIALIZABLE)
public class SysFileUploader {

    private static final long MAX_IMAGE_PIXELS = 16_000_000L;
    private static final Set<String> IMAGE_FORMATS = Set.of("jpg", "jpeg", "png", "gif", "bmp");

    private final FileStorageService storage;
    private final SysFileConvert sysFileConvert;

    public SysFileUploadResult upload(MultipartFile file) {
        return upload(file, SysFileUploadOptions.DEFAULT);
    }

    public SysFileUploadResult upload(MultipartFile file, SysFileUploadOptions options) {
        return save(file, file, file.getOriginalFilename(), file.getContentType(), file.getSize(), options);
    }

    /** 用于业务已在内存中生成的内容，普通表单上传保留 MultipartFile。 */
    public SysFileUploadResult upload(byte[] content, String name, String contentType, SysFileUploadOptions options) {
        return save(content, new ByteArrayResource(content), name, contentType, content.length, options);
    }

    private SysFileUploadResult save(Object file, InputStreamSource source, String name, String contentType,
                                    long size, SysFileUploadOptions options) {
        String ext = FileNameUtil.getSuffix(name);
        validateLimits(size, ext, options);
        if (StrUtil.isBlank(name) || name.length() > 500 || name.contains("/") || name.contains("\\")
                || name.chars().anyMatch(Character::isISOControl) || ".".equals(name) || "..".equals(name)
                || StrUtil.length(contentType) > 128) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT);
        }
        if (ext.length() > 30 || options.getPath() == null || options.getPath().length() > 500
                || !options.getPath().matches("(?:[\\w-]+/)+")
                || options.getThumbnailSize() < 0 || options.getThumbnailSize() > 320) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT);
        }
        // 加入已有事务时 Spring 不会提升外层隔离级别，必须在写入物理文件之前检查。
        if (TransactionSynchronizationManager.isActualTransactionActive()
                && !Integer.valueOf(Isolation.SERIALIZABLE.value()).equals(
                        TransactionSynchronizationManager.getCurrentTransactionIsolationLevel())) {
            throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE, "文件上传需要 SERIALIZABLE 事务");
        }
        try {
            var request = storage.of(file, name, contentType, size).setPath(options.getPath());
            if (options.getThumbnailSize() > 0) {
                prepareThumbnail(request, source, options.getThumbnailSize());
            }
            // 只为这次上传追加回滚处理，保留平台、记录器和应用注册的切面。
            var aspects = new ArrayList<>(storage.getAspectList());
            aspects.add(new SysFileUploadAspect());
            var info = request.upload(storage.getFileStorage(request.getPlatform()), storage.getFileRecorder(), aspects);
            if (info == null || StrUtil.isBlank(info.getId())) {
                throw new BusinessException(ResultCode.FILE_STORAGE_ERROR);
            }
            return sysFileConvert.toUploadResult(info);
        } catch (PessimisticLockingFailureException failure) {
            throw failure;
        } catch (DataAccessException failure) {
            log.error("文件记录写入失败，目录 {}", options.getPath(), failure);
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        } catch (FileStorageRuntimeException | IORuntimeException failure) {
            log.error("文件上传失败，目录 {}", options.getPath(), failure);
            throw new BusinessException(ResultCode.FILE_STORAGE_ERROR);
        }
    }

    public static void validateLimits(Long size, String ext, SysFileUploadOptions options) {
        if (size == null || size <= 0) {
            throw new BusinessException(ResultCode.EMPTY_FILE);
        }
        if (size > Math.min(SysFileUploadOptions.MAX_BYTES, options.getMaxBytes())) {
            throw new BusinessException(ResultCode.CONTENT_TOO_LARGE);
        }
        if (!options.getAllowedExtensions().isEmpty()
                && options.getAllowedExtensions().stream().noneMatch(type -> type.equalsIgnoreCase(ext))) {
            throw new BusinessException(ResultCode.UNSUPPORTED_FILE_TYPE);
        }
    }

    private static void prepareThumbnail(UploadPretreatment request, InputStreamSource source, int edge) {
        // 独立读取图片头和缩略图输入流，避免在原文件上传流上执行大范围 mark/reset。
        try (var input = source.getInputStream(); var header = new MemoryCacheImageInputStream(input)) {
            var readers = ImageIO.getImageReaders(header);
            if (!readers.hasNext()) {
                return;
            }
            var reader = readers.next();
            try {
                reader.setInput(header, true, true);
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!IMAGE_FORMATS.contains(format)) {
                    return;
                }
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || (long) width * height > MAX_IMAGE_PIXELS) {
                    return;
                }
                request.setThumbnailSuffix("jpeg".equals(format) || "jpg".equals(format) ? ".min.jpg" : ".min.png");
                try (var image = source.getInputStream()) {
                    request.thumbnailOf(image, builder -> builder.size(Math.min(width, edge), Math.min(height, edge)));
                }
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException failure) {
            request.clearThumbnail();
            log.warn("生成缩略图失败，保留原文件，目录 {}", request.getPath(), failure);
        }
    }
}
