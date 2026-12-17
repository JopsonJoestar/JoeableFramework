package com.joeableframework.admin.basedata;

import com.joeableframework.admin.modules.basedata.convert.SysFileConvert;
import com.joeableframework.admin.modules.basedata.file.SysFileUploadOptions;
import com.joeableframework.admin.modules.basedata.file.SysFileUploader;
import com.joeableframework.core.exception.BusinessException;
import org.dromara.x.file.storage.core.FileInfo;
import org.dromara.x.file.storage.core.FileStorageProperties;
import org.dromara.x.file.storage.core.FileStorageService;
import org.dromara.x.file.storage.core.FileStorageServiceBuilder;
import org.dromara.x.file.storage.core.recorder.DefaultFileRecorder;
import org.dromara.x.file.storage.spring.file.MultipartFileWrapperAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SysFileUploaderTest {

    @TempDir
    Path directory;
    private FileInfo recorded;
    private FileStorageService storage;
    private SysFileUploader uploader;

    @BeforeEach
    void setUp() {
        var properties = new FileStorageProperties();
        properties.setDefaultPlatform("test");
        var local = new FileStorageProperties.LocalPlusConfig();
        local.setPlatform("test");
        local.setStoragePath(directory.toString().replace('\\', '/') + "/");
        local.setDomain("xfile://test/");
        properties.setLocalPlus(List.of(local));
        storage = FileStorageServiceBuilder.create(properties).useDefault()
                .addFileWrapperAdapter(new MultipartFileWrapperAdapter()).build();
        storage.setFileRecorder(new DefaultFileRecorder() {
            @Override
            public boolean save(FileInfo info) {
                recorded = info.setId("file");
                return true;
            }
        });
        uploader = new SysFileUploader(storage, Mappers.getMapper(SysFileConvert.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"png", "jpg", "gif", "bmp"})
    void generatesNativeThumbnailsPreservingOriginal(String format) throws IOException {
        var bytes = image(format, 960, 480);
        var result = uploader.upload(new MockMultipartFile("file", "明细." + format, "application/octet-stream", bytes));
        assertThat(result.getSysFileId()).isEqualTo("file");
        assertThat(result.getHasThumbnail()).isTrue();
        assertThat(result.getFileSize()).isEqualTo(bytes.length);
        assertThat(recorded.getPath()).isEqualTo("files/");
        assertThat(storage.download(recorded).bytes()).isEqualTo(bytes);
        var thumbnail = ImageIO.read(new ByteArrayInputStream(storage.downloadTh(recorded).bytes()));
        assertThat(thumbnail.getWidth()).isEqualTo(320);
        assertThat(thumbnail.getHeight()).isEqualTo(160);
        assertThat(recorded.getThContentType()).isEqualTo(format.equals("jpg") ? "image/jpeg" : "image/png");
        assertThat(storage.delete(recorded)).isTrue();
        assertThat(directory.resolve("files")).isEmptyDirectory();
    }

    @Test
    void preservesAlphaAndNeverEnlargesSmallImages() throws IOException {
        uploader.upload(new MockMultipartFile("file", "小图.PNG", "image/png", image("png", 100, 50)));
        var small = ImageIO.read(new ByteArrayInputStream(storage.downloadTh(recorded).bytes()));
        assertThat(small.getWidth()).isEqualTo(100);
        assertThat(small.getHeight()).isEqualTo(50);
        assertThat(small.getColorModel().hasAlpha()).isTrue();
        uploader.upload(image("png", 256, 256), "avatar.png", "image/png", SysFileUploadOptions.builder()
                .path("avatars/").thumbnailSize(72).allowedExtension("PNG").build());
        assertThat(ImageIO.read(new ByteArrayInputStream(storage.downloadTh(recorded).bytes())).getWidth()).isEqualTo(72);
    }

    @Test
    void acceptsOtherTypesWithoutThumbnailAndAppliesBusinessLimits() {
        for (String name : List.of("archive.zip", "README", "corrupt.png", "picture.webp")) {
            var file = new MockMultipartFile("file", name, null, new byte[]{1, 2});
            assertThat(uploader.upload(file).getHasThumbnail()).isFalse();
            assertThat(storage.download(recorded).bytes()).containsExactly(1, 2);
        }
        var options = SysFileUploadOptions.builder().maxBytes(2L).allowedExtension("TXT").build();
        var text = new MockMultipartFile("file", "a.txt", "text/plain", new byte[]{1, 2});
        assertThat(uploader.upload(text, options).getFileExt()).isEqualTo("txt");
        assertThat(assertThrows(BusinessException.class, () -> uploader.upload(
                new MockMultipartFile("file", "x.zip", null, new byte[]{1}), options)).getCode()).isEqualTo(4121);
        assertThat(assertThrows(BusinessException.class, () -> uploader.upload(
                new MockMultipartFile("file", "a.txt", null, new byte[3]), options)).getCode()).isEqualTo(4013);
        assertThat(assertThrows(BusinessException.class, () -> uploader.upload(
                new MockMultipartFile("file", new byte[0]))).getCode()).isEqualTo(4120);
        long limit = 104_857_600L;
        SysFileUploader.validateLimits(limit, "", SysFileUploadOptions.DEFAULT);
        assertThat(assertThrows(BusinessException.class, () -> SysFileUploader.validateLimits(limit + 1, "",
                SysFileUploadOptions.builder().maxBytes(limit * 2).build())).getCode()).isEqualTo(4013);
    }

    @Test
    void detectsImagesFromContentEvenWhenTheOriginalHasNoExtension() throws IOException {
        byte[] bytes = image("png", 420, 210);
        var file = new MockMultipartFile("file", "scan", "application/octet-stream", bytes);
        assertThat(uploader.upload(file).getHasThumbnail()).isTrue();
        assertThat(storage.download(recorded).bytes()).isEqualTo(bytes);
        assertThat(uploader.upload(new MockMultipartFile("file", "scan.png", "image/png", bytes),
                SysFileUploadOptions.builder().thumbnailSize(0).build()).getHasThumbnail()).isFalse();
    }

    @Test
    void rejectsWeakerOuterTransactionBeforeWriting() {
        TransactionSynchronizationManager.setActualTransactionActive(true);
        TransactionSynchronizationManager.setCurrentTransactionIsolationLevel(Connection.TRANSACTION_READ_COMMITTED);
        try {
            var file = new MockMultipartFile("file", "test", null, new byte[]{1});
            assertThat(assertThrows(BusinessException.class, () -> uploader.upload(file)).getCode()).isEqualTo(4105);
            assertThat(directory).isEmptyDirectory();
        } finally {
            TransactionSynchronizationManager.clear();
        }
    }

    @Test
    void skipsLargeImageBeforeDecoding() throws IOException {
        var bytes = image("bmp", 4, 2);
        java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                .putInt(18, 5000).putInt(22, 4000);
        var result = uploader.upload(new MockMultipartFile("file", "large.bmp", "image/bmp", bytes));
        assertThat(result.getHasThumbnail()).isFalse();
        assertThat(storage.download(recorded).bytes()).isEqualTo(bytes);
    }

    @ParameterizedTest
    @ValueSource(strings = {"false", "exception", "write", "outer"})
    void rollbackUsesOnlyPlatformForBothFiles(String reason) throws IOException {
        storage.setFileRecorder(new DefaultFileRecorder() {
            @Override
            public boolean save(FileInfo info) {
                if (reason.equals("exception")) {
                    throw new CannotAcquireLockException("busy");
                }
                if (reason.equals("write")) {
                    throw new DataIntegrityViolationException("write");
                }
                info.setId("new");
                return !reason.equals("false");
            }

            @Override
            public boolean delete(String url) {
                throw new AssertionError("回滚不得再次调用记录器");
            }
        });
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        TransactionSynchronizationManager.setCurrentTransactionIsolationLevel(Connection.TRANSACTION_SERIALIZABLE);
        try {
            var file = new MockMultipartFile("file", "photo.png", "image/png", image("png", 64, 32));
            switch (reason) {
                case "exception" -> assertThrows(CannotAcquireLockException.class, () -> uploader.upload(file));
                case "write" -> assertThat(assertThrows(BusinessException.class, () -> uploader.upload(file))
                        .getCode()).isEqualTo(5101);
                case "false" -> assertThat(assertThrows(BusinessException.class, () -> uploader.upload(file))
                        .getCode()).isEqualTo(5105);
                default -> assertThat(uploader.upload(file).getSysFileId()).isEqualTo("new");
            }
            var synchronizations = TransactionSynchronizationManager.getSynchronizations();
            assertThat(synchronizations).hasSize(1);
            var cleanup = synchronizations.getFirst();
            cleanup.afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
            cleanup.afterCompletion(TransactionSynchronization.STATUS_UNKNOWN);
            try (var paths = Files.list(directory.resolve("files"))) {
                assertThat(paths).hasSize(2);
            }
            cleanup.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            assertThat(directory.resolve("files")).isEmptyDirectory();
        } finally {
            TransactionSynchronizationManager.clear();
        }
    }

    private static byte[] image(String format, int width, int height) throws IOException {
        var image = new BufferedImage(width, height, format.equals("png")
                ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        var output = new ByteArrayOutputStream();
        assertThat(ImageIO.write(image, format, output)).isTrue();
        return output.toByteArray();
    }
}
