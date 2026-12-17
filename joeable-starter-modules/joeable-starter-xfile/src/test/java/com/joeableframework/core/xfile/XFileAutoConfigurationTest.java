package com.joeableframework.core.xfile;

import com.joeableframework.core.config.XFileWebMvcAutoConfiguration;
import org.dromara.x.file.storage.core.FileInfo;
import org.dromara.x.file.storage.core.FileStorageService;
import org.dromara.x.file.storage.core.platform.LocalPlusFileStorage;
import org.dromara.x.file.storage.core.recorder.DefaultFileRecorder;
import org.dromara.x.file.storage.core.recorder.FileRecorder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.GenericApplicationContext;

import javax.sql.DataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XFileAutoConfigurationTest {

    @Test
    void dependencyEnablesPrivateLocalPlusWithoutADataSource() {
        try (var application = start(Map.of(), beans -> {})) {
            FileStorageService storage = application.getBean(FileStorageService.class);
            LocalPlusFileStorage local = assertInstanceOf(LocalPlusFileStorage.class, storage.getFileStorage());
            assertEquals("joeable-local-plus", local.getPlatform());
            assertEquals(Path.of("uploads/private").toAbsolutePath().normalize(),
                    Path.of(local.getStoragePath()).normalize());
            assertTrue(local.getStoragePath().endsWith("/"));
            assertEquals("xfile://joeable-local-plus/", local.getDomain());
            assertEquals(Boolean.FALSE, application.getEnvironment()
                    .getProperty("dromara.x-file-storage.local-plus[0].enable-access", Boolean.class));
            assertInstanceOf(DefaultFileRecorder.class, storage.getFileRecorder());
            assertTrue(application.getBeansOfType(DataSource.class).isEmpty());
            assertTrue(application.getBeansOfType(XFileWebMvcAutoConfiguration.class).isEmpty());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"joeable-local-plus", "attachment-files"})
    void explicitPlatformAndDirectoryOverrideTheDefaults(String platform, @TempDir Path directory) {
        try (var application = start(localProperties(directory, platform), beans -> {})) {
            FileStorageService storage = application.getBean(FileStorageService.class);
            LocalPlusFileStorage local = assertInstanceOf(LocalPlusFileStorage.class, storage.getFileStorage());
            assertEquals(platform, local.getPlatform());
            assertEquals(directory, Path.of(local.getStoragePath()).normalize());
            assertEquals(1, storage.getFileStorageList().size());
        }
    }

    @Test
    void uploadsDownloadsAndDeletesByFileInfo(@TempDir Path directory) {
        try (var application = start(localProperties(directory, "joeable-local-plus"), beans -> {})) {
            FileStorageService storage = application.getBean(FileStorageService.class);
            byte[] content = {1, 2, 3};
            FileInfo uploaded = storage.of(content, "local.txt").upload();
            Path target = directory.resolve(uploaded.getFilename());
            assertTrue(Files.isRegularFile(target));
            assertArrayEquals(content, storage.download(uploaded).bytes());
            assertTrue(storage.delete(uploaded));
            assertTrue(Files.notExists(target));
        }
    }

    @Test
    void completesLocalPlusWithOnlyTheLatestPartForEachNumber(@TempDir Path directory) {
        try (var application = start(localProperties(directory, "joeable-local-plus"), beans -> {})) {
            var storage = application.getBean(FileStorageService.class);
            var session = storage.initiateMultipartUpload().setOriginalFilename("parts.bin").init();
            storage.uploadPart(session, 1, new byte[]{'A'}).upload();
            var first = storage.uploadPart(session, 1, new byte[]{'B'}).upload();
            var second = storage.uploadPart(session, 2, new byte[]{'C'}).upload();
            // LocalPlus 2.3.0 的平台清单包含重传历史，显式传入有效分片。
            var completed = storage.completeMultipartUpload(session)
                    .setPartInfoList(List.of(first, second)).complete();
            assertArrayEquals(new byte[]{'B', 'C'}, storage.download(completed).bytes());
        }
    }

    @Test
    void abortsLocalPartsAndAsksRecorderToRemoveTheSessionOnce(@TempDir Path directory) {
        var recorder = new DefaultFileRecorder() {
            int calls;
            String url;
            String uploadId;

            @Override
            public boolean delete(String url) {
                calls++;
                this.url = url;
                return true;
            }

            @Override
            public void deleteFilePartByUploadId(String uploadId) {
                this.uploadId = uploadId;
            }
        };
        try (var application = start(localProperties(directory, "joeable-local-plus"),
                beans -> beans.registerBean(FileRecorder.class, () -> recorder))) {
            var storage = application.getBean(FileStorageService.class);
            var session = storage.initiateMultipartUpload().setOriginalFilename("cancel.bin").init();
            storage.uploadPart(session, 1, new byte[]{1}).upload();
            storage.abortMultipartUpload(session).abort();
            assertEquals(session.getUploadId(), recorder.uploadId);
            assertEquals(session.getUrl(), recorder.url);
            assertEquals(1, recorder.calls);
        }
    }

    @Test
    void usesAnApplicationRecorderForUrlOperations(@TempDir Path directory) {
        FileRecorder applicationRecorder = new DefaultFileRecorder() {
            private final Map<String, FileInfo> files = new HashMap<>();

            @Override
            public boolean save(FileInfo fileInfo) {
                files.put(fileInfo.getUrl(), fileInfo);
                return true;
            }

            @Override
            public FileInfo getByUrl(String url) {
                return files.get(url);
            }

            @Override
            public boolean delete(String url) {
                return files.remove(url) != null;
            }
        };
        try (var application = start(localProperties(directory, "joeable-local-plus"),
                beans -> beans.registerBean(FileRecorder.class, () -> applicationRecorder))) {
            FileStorageService storage = application.getBean(FileStorageService.class);
            assertSame(applicationRecorder, storage.getFileRecorder());
            byte[] content = {1, 2, 3};
            FileInfo uploaded = storage.of(content, "recorded.txt").upload();
            String url = uploaded.getUrl();
            assertSame(uploaded, storage.getFileInfoByUrl(url));
            assertArrayEquals(content, storage.download(url).bytes());
            assertTrue(storage.delete(url));
            assertNull(storage.getFileInfoByUrl(url));
        }
    }

    @Test
    void backsOffWhenTheApplicationProvidesItsStorageService() {
        FileStorageService applicationService = new FileStorageService();
        try (var application = start(Map.of(),
                beans -> beans.registerBean(FileStorageService.class, () -> applicationService))) {
            assertSame(applicationService, application.getBean(FileStorageService.class));
            assertTrue(application.getBeansOfType(FileRecorder.class).isEmpty());
        }
    }

    private static ConfigurableApplicationContext start(Map<String, Object> properties,
            Consumer<GenericApplicationContext> configureBeans) {
        SpringApplication application = new SpringApplication(TestApplication.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setLogStartupInfo(false);
        Map<String, Object> defaults = new HashMap<>(properties);
        defaults.put("spring.main.banner-mode", "off");
        defaults.put("logging.level.root", "off");
        defaults.put("logging.file.path", "");
        application.setDefaultProperties(defaults);
        application.addInitializers(context -> configureBeans.accept((GenericApplicationContext) context));
        return application.run();
    }

    private static Map<String, Object> localProperties(Path directory, String platform) {
        return Map.of("dromara.x-file-storage.default-platform", platform,
                "dromara.x-file-storage.local-plus[0].platform", platform,
                "dromara.x-file-storage.local-plus[0].enable-storage", true,
                "dromara.x-file-storage.local-plus[0].enable-access", false,
                "dromara.x-file-storage.local-plus[0].domain", "xfile://" + platform + "/",
                "dromara.x-file-storage.local-plus[0].storage-path", directory.toString().replace('\\', '/') + "/");
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    static class TestApplication {
    }
}
