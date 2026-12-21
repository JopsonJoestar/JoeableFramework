package com.joeableframework.admin.modules.designer.data;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@ConfigurationProperties("joeable.designer.external-api")
public class ExternalReportApiProperties {
    private List<String> allowedBaseUrls = new ArrayList<>();
    private Map<String, Credential> credentials = new LinkedHashMap<>();

    @Getter
    @Setter
    public static class Credential {
        private String description;
        private String baseUrl;
        private String type;
        private String header;
        private String value;
    }
}
