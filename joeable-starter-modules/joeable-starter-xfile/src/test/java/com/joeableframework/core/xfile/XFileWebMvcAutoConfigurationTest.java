package com.joeableframework.core.xfile;

import com.joeableframework.core.config.XFileWebMvcAutoConfiguration;
import org.dromara.x.file.storage.core.FileStorageService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.handler.SimpleUrlHandlerMapping;
import org.springframework.web.servlet.resource.ResourceHttpRequestHandler;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class XFileWebMvcAutoConfigurationTest {

    @Test
    void mapsOnlyThePublicDirectoryEvenWithCustomStorage() {
        var service = new FileStorageService();
        new WebApplicationContextRunner().withUserConfiguration(TestApplication.class)
                .withBean(FileStorageService.class, () -> service)
                .run(context -> {
                    assertThat(context).hasSingleBean(XFileWebMvcAutoConfiguration.class);
                    assertThat(context.getBean(FileStorageService.class)).isSameAs(service);
                    var mapping = context.getBean("resourceHandlerMapping", SimpleUrlHandlerMapping.class);
                    assertThat(mapping.getHandlerMap()).containsOnlyKeys("/uploads/**");
                    var handler = (ResourceHttpRequestHandler) mapping.getHandlerMap().get("/uploads/**");
                    assertThat(handler.getLocations()).singleElement().satisfies(resource ->
                            assertThat(resource.getFile().toPath()).isEqualTo(Path.of("uploads/public").toAbsolutePath()));
                });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @EnableAutoConfiguration
    static class TestApplication {
    }
}
