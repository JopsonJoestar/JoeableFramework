package com.joeableframework.admin.modules.system.avatar;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

public final class AvatarImageProcessor {

    private static final int AVATAR_SIZE = 256;
    private static final int MAX_AVATAR_BYTES = 1024 * 1024;

    private AvatarImageProcessor() {
    }

    public static byte[] toPng(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException(ResultCode.EMPTY_FILE);
        }
        if (file.getSize() > MAX_AVATAR_BYTES) {
            throw new BusinessException(ResultCode.CONTENT_TOO_LARGE);
        }
        if (!MediaType.IMAGE_PNG_VALUE.equalsIgnoreCase(file.getContentType())) {
            throw new BusinessException(ResultCode.UNSUPPORTED_FILE_TYPE);
        }
        // 仅使用 PNG 解码器。先校验图片头中的尺寸，再解码像素并丢弃原始元数据。
        var reader = ImageIO.getImageReadersByFormatName("png").next();
        try (var input = file.getInputStream(); var stream = new MemoryCacheImageInputStream(input)) {
            reader.setInput(stream, true, true);
            if (reader.getWidth(0) != AVATAR_SIZE || reader.getHeight(0) != AVATAR_SIZE) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "头像尺寸必须为 256 × 256 像素");
            }
            var image = reader.read(0);
            var output = new ByteArrayOutputStream();
            if (!ImageIO.write(image, "png", output)) {
                throw new BusinessException(ResultCode.FILE_PROCESSING_FAILED);
            }
            return output.toByteArray();
        } catch (IOException | IllegalArgumentException failure) {
            throw new BusinessException(ResultCode.UNSUPPORTED_FILE_TYPE, "请上传有效的 PNG 头像");
        } finally {
            reader.dispose();
        }
    }
}
