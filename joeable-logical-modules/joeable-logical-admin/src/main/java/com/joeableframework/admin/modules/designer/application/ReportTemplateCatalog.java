package com.joeableframework.admin.modules.designer.application;

import com.joeableframework.admin.modules.designer.engine.ReportException;

import com.joeableframework.admin.modules.designer.domain.dto.record.ReportTemplateCommands;
import com.joeableframework.admin.modules.designer.data.ReportBuiltinTemplate;
import com.joeableframework.admin.modules.designer.dto.record.Contents;
import com.joeableframework.core.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

@Slf4j
@Component
public class ReportTemplateCatalog {
    private static final String ROOT = "classpath:designer/templates/";
    private final ResourceLoader resources;
    private final ReportTemplatePackages packages;

    private final List<ReportBuiltinTemplate> templates;

    public ReportTemplateCatalog(ReportTemplatePackages packages, ResourceLoader resources, List<ReportBuiltinTemplate> templates) {
        this.resources = resources;
        this.packages = packages;
        this.templates = List.copyOf(templates);
    }

    public boolean isBusiness(String code) {
        return templates.stream().anyMatch(template -> template.getReportCode().equals(code));
    }

    public List<ReportBuiltinTemplate> entries() {
        var entries = templates;
        var codes = new HashSet<String>();
        for (var entry : entries) {
            require(entry.getReportCode() != null && !entry.getReportCode().isBlank()
                    && entry.getReportCode().equals(entry.getReportCode().trim()) && entry.getReportCode().length() <= 50,
                    "内置模板代码无效");
            require(codes.add(entry.getReportCode().toLowerCase(Locale.ROOT)), "内置模板代码重复：" + entry.getReportCode());
            require(entry.getReportName() != null && !entry.getReportName().isBlank() && entry.getReportName().length() <= 100,
                    "内置模板名称无效：" + entry.getReportCode());
            require(entry.getPackageFile() != null && entry.getPackageFile().matches("[A-Za-z0-9_-][A-Za-z0-9_.-]*\\.zip"),
                    "内置模板包文件名无效：" + entry.getReportCode());
            require(resources.getResource(ROOT + entry.getPackageFile()).exists(), "内置模板包不存在：" + entry.getReportCode());
        }
        return entries;
    }

    public List<ReportTemplateCommands.Choice> choices() {
        return entries().stream().map(e -> new ReportTemplateCommands.Choice(e.getReportCode(), e.getReportName())).toList();
    }

    public ReportBuiltinTemplate entry(String code) {
        return entries().stream().filter(e -> e.getReportCode().equals(code)).findFirst()
                .orElseThrow(() -> new ReportException("内置模板不存在，请重新选择"));
    }

    public Contents read(ReportBuiltinTemplate entry) {
        try (var input = resources.getResource(ROOT + entry.getPackageFile()).getInputStream()) {
            return packages.read(input.readNBytes(30 * 1024 * 1024 + 1));
        } catch (IOException exception) {
            log.warn("内置模板包读取失败 code={}", entry.getReportCode(), exception);
            throw new ReportException("内置模板包读取失败：" + entry.getReportCode());
        }
    }
}
