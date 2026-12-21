package com.joeableframework.admin.modules.designer.application;

import com.joeableframework.admin.modules.designer.engine.ReportException;

import com.joeableframework.admin.modules.basedata.domain.dto.result.SysFileUploadResult;
import com.joeableframework.admin.modules.basedata.service.ISysFileService;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import com.joeableframework.admin.modules.basedata.file.SysFileUploader;
import com.joeableframework.admin.modules.basedata.file.SysFileUploadOptions;
import com.joeableframework.admin.modules.basedata.facade.ISysFileFacade;
import org.dromara.x.file.storage.core.FileStorageService;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

@Component
@RequiredArgsConstructor
public class ReportFiles {
    private final ISysFileService files;
    private final SysFileUploader uploader;
    private final ISysFileFacade fileFacade;
    private static final SysFileUploadOptions IMAGE = SysFileUploadOptions.builder().path("reports/")
            .allowedExtension("png").maxBytes(30L * 1024 * 1024).build();

    public Set<String> ids(ReportDefinition definition) {
        Set<String> ids = new HashSet<>();
        if (definition == null) return ids;
        if (definition.getThumbnailFileId() != null) ids.add(definition.getThumbnailFileId());
        for (var sheet : definition.getSheets()) {
            if (sheet.getPrint().getBackgroundFileId() != null) ids.add(sheet.getPrint().getBackgroundFileId());
            sheet.getLayers().stream().filter(l -> l.getFileId() != null).forEach(l -> ids.add(l.getFileId()));
        }
        return ids;
    }

    public void validate(ReportDefinition definition, Set<String> alreadyReferenced) {
        var uploaded = ids(definition);
        uploaded.removeAll(alreadyReferenced);
        if (!uploaded.isEmpty()) {
            fileFacade.validateReferences(uploaded, IMAGE);
            for (String fileId : uploaded) {
                var image = files.getOptById(fileId).orElse(null);
                require(image != null && IMAGE.getPath().equals(image.getFilePath())
                        && "image/png".equals(image.getContentType()), "仅可引用报表图片");
            }
        }
    }

    public byte[] read(ReportDefinition definition, String fileId) {
        require(fileId != null && fileId.matches("[a-f0-9]{32}"), "图片标识无效");
        var file = files.getOptById(fileId).orElse(null);
        require(file != null && IMAGE.getPath().equals(file.getFilePath()) && "image/png".equals(file.getContentType()), "报表图片不存在");
        require(ids(definition).contains(fileId) || SecurityUtil.requireLoginUser().getSysUserId().equals(file.getCreateId()), "图片未关联当前报表");
        require(file.getFileSize() != null && file.getFileSize() <= 30 * 1024 * 1024, "报表图片超过大小限制");
        return normalize(fileFacade.readReference(file));
    }
    public static byte[] normalize(byte[] bytes) {
        require(bytes.length<=30*1024*1024,"报表图片超过 30MB");
        try (var input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(input);
            require(readers.hasNext(), "报表图片无法解析");
            var reader = readers.next();
            BufferedImage image;
            try {
                reader.setInput(input);
                int width = reader.getWidth(0), height = reader.getHeight(0);
                require(width > 0 && height > 0 && width <= 4096 && height <= 4096
                        && (long) width * height <= 16000000, "报表图片格式或尺寸无效");
                image = reader.read(0);
            } finally { reader.dispose(); }
            ByteArrayOutputStream normalized = new ByteArrayOutputStream();
            ImageIO.write(image, "PNG", normalized);
            require(normalized.size()<=30*1024*1024,"报表图片规范化后超过 30MB");
            return normalized.toByteArray();
        } catch (IOException ex) { throw new IllegalStateException("报表图片读取失败", ex); }
    }

    public SysFileUploadResult upload(MultipartFile file) {
        require(file.getSize() <= IMAGE.getMaxBytes(), "报表图片超过大小限制");
        try {
            return uploader.upload(new ReportTemplatePackages.ImagePart(normalize(file.getBytes())), IMAGE);
        } catch (IOException failure) {
            throw new ReportException("报表图片读取失败", failure);
        }
    }
}
