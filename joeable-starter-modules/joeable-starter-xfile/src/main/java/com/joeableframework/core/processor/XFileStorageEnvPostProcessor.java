package com.joeableframework.core.processor;

import com.joeableframework.core.constant.XFileConstant;
import org.dromara.x.file.storage.spring.SpringFileStorageProperties.SpringLocalPlusConfig;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.env.DefaultPropertiesPropertySource;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.ConfigurableEnvironment;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

@Order(Ordered.LOWEST_PRECEDENCE)
public class XFileStorageEnvPostProcessor implements EnvironmentPostProcessor {

    private static final String PREFIX = "dromara.x-file-storage.";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Binder binder = Binder.get(environment);
        var defaultPlatform = binder.bind(PREFIX + "default-platform", String.class);
        Map<String, Object> defaults = new HashMap<>();
        if (!defaultPlatform.isBound()) {
            defaults.put(PREFIX + "default-platform", XFileConstant.DEFAULT_LOCAL_PLATFORM);
        }
        if (XFileConstant.DEFAULT_LOCAL_PLATFORM.equals(defaultPlatform.orElse(XFileConstant.DEFAULT_LOCAL_PLATFORM))
                && !binder.bind(PREFIX + "local-plus", Bindable.listOf(SpringLocalPlusConfig.class)).isBound()) {
            String storagePath = XFileConstant.PRIVATE_FILE_DIRECTORY.toAbsolutePath().normalize()
                    .toString().replace(File.separatorChar, '/') + "/";
            defaults.putAll(Map.of(
                    PREFIX + "local-plus[0].platform", XFileConstant.DEFAULT_LOCAL_PLATFORM,
                    PREFIX + "local-plus[0].enable-storage", true,
                    PREFIX + "local-plus[0].enable-access", false,
                    PREFIX + "local-plus[0].domain", "xfile://" + XFileConstant.DEFAULT_LOCAL_PLATFORM + "/",
                    PREFIX + "local-plus[0].storage-path", storagePath));
        }
        DefaultPropertiesPropertySource.addOrMerge(defaults, environment.getPropertySources());
    }
}
