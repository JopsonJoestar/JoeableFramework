package com.joeableframework.admin.modules.designer.application;

import com.joeableframework.admin.modules.designer.engine.ReportException;

import com.joeableframework.core.domain.result.ResultCode;

import com.joeableframework.admin.modules.designer.domain.dto.record.ReportFontInfo;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.Style;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.Sheet;
import com.joeableframework.core.exception.BusinessException;
import com.lowagie.text.pdf.BaseFont;
import cn.hutool.crypto.digest.DigestUtil;
import tools.jackson.core.type.TypeReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.*;

/** 浏览器与 PDF 共用的受控字体文件及变体目录。 */
@Component
@Slf4j
public class ReportFonts {
    public static final String DEFAULT = "Noto Sans SC";
    private static final String LATIN_RANGE = "U+0000-024F,U+1E00-1EFF,U+2000-206F,U+20A0-20CF,U+2100-214F";
    private record Definition(String label, String category, String regular, String bold, String italic, String boldItalic, boolean bundled) { }
    private record BundledFace(String file, int weight, boolean italic, String sha256, String version) { }
    private record BundledFont(String family, String label, String category, List<BundledFace> faces) { }
    public record Resource(byte[] bytes, BaseFont font, int weight, boolean italic, String version) { }
    public record Run(String text, Resource face) { }
    private static final Map<String, Definition> DEFINITIONS = new LinkedHashMap<>();
    private static final Map<String, BundledFace> BUNDLED_FACES = new HashMap<>();
    static {
        try (var input = new ClassPathResource("designer/fonts/bundled-fonts.json").getInputStream()) {
            List<BundledFont> fonts = ReportJson.createMapper().readValue(input, new TypeReference<>() { });
            for (var font : fonts) {
                Map<String, String> files = new HashMap<>();
                for (var face : font.faces()) {
                    if (!face.file().matches("(?i)[A-Za-z0-9_-]+\\.(ttf|otf|ttc)") || !face.sha256().matches("[a-f0-9]{64}") || !face.version().matches("[a-f0-9]{64}")
                            || !Set.of(400, 700).contains(face.weight()) || BUNDLED_FACES.putIfAbsent(face.file(), face) != null)
                        throw new IllegalStateException("内置字体字形清单无效");
                    if (files.put(face.weight() + ":" + face.italic(), face.file()) != null) throw new IllegalStateException("内置字体字形重复");
                }
                if (!files.containsKey("400:false") || DEFINITIONS.putIfAbsent(font.family(), new Definition(font.label(), font.category(), files.get("400:false"), files.get("700:false"), files.get("400:true"), files.get("700:true"), true)) != null)
                    throw new IllegalStateException("内置字体家族清单无效");
            }
        } catch (IOException ex) { throw new IllegalStateException("内置字体清单读取失败", ex); }
        define("SimSun", "宋体", "中文", "simsun.ttc", null, null, null);
        define("SimHei", "黑体", "中文", "simhei.ttf", null, null, null);
        define("FangSong", "仿宋", "中文", "simfang.ttf", null, null, null);
        define("KaiTi", "楷体", "中文", "simkai.ttf", null, null, null);
        define("Microsoft YaHei", "微软雅黑", "中文", "msyh.ttc", "msyhbd.ttc", null, null);
        define("LiSu", "隶书", "中文", "simli.ttf", null, null, null);
        define("STZhongsong", "华文中宋", "中文", "stzhongs.ttf", null, null, null);
        define("STXingkai", "华文行楷", "中文", "stxingka.ttf", null, null, null);
        define("Arial", "Arial", "英文", "arial.ttf", "arialbd.ttf", "ariali.ttf", "arialbi.ttf");
        define("Times New Roman", "Times New Roman", "英文", "times.ttf", "timesbd.ttf", "timesi.ttf", "timesbi.ttf");
        define("Courier New", "Courier New", "英文", "cour.ttf", "courbd.ttf", "couri.ttf", "courbi.ttf");
        define("Calibri", "Calibri", "英文", "calibri.ttf", "calibrib.ttf", "calibrii.ttf", "calibriz.ttf");
        define("Cambria", "Cambria", "英文", "cambria.ttc", "cambriab.ttf", "cambriai.ttf", "cambriaz.ttf");
        define("Tahoma", "Tahoma", "英文", "tahoma.ttf", "tahomabd.ttf", null, null);
        define("Verdana", "Verdana", "英文", "verdana.ttf", "verdanab.ttf", "verdanai.ttf", "verdanaz.ttf");
        define("Georgia", "Georgia", "英文", "georgia.ttf", "georgiab.ttf", "georgiai.ttf", "georgiaz.ttf");
        define("Comic Sans MS", "Comic Sans MS", "英文", "comic.ttf", "comicbd.ttf", "comici.ttf", "comicz.ttf");
    }
    private static void define(String family, String label, String category, String regular, String bold, String italic, String boldItalic) {
        DEFINITIONS.putIfAbsent(family, new Definition(label, category, regular, bold, italic, boldItalic, false));
    }
    private final Path directory;
    private final Map<String, Resource> cache = new HashMap<>();

    public ReportFonts(@Value("${joeable.designer.font-directory:}") String directory) {
        this.directory = directory == null || directory.isBlank() ? null : Path.of(directory).toAbsolutePath().normalize();
    }
    public static boolean supported(String family) { return DEFINITIONS.containsKey(family); }
    public static String key(String family, boolean bold, boolean italic) { return family + ":" + (bold ? 700 : 400) + ":" + (italic ? "italic" : "normal"); }
    private Path path(String file) throws IOException {
        if (directory == null || !Files.isDirectory(directory)) return null;
        Path root = directory.toRealPath();
        try (var entries = Files.list(root)) {
            Path result = entries.filter(p -> p.getFileName().toString().equalsIgnoreCase(file)
                    && Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS)).findFirst().orElse(null);
            return result != null && result.toRealPath().startsWith(root) ? result : null;
        }
    }
    private String filename(Definition definition, boolean bold, boolean italic) {
        return bold && italic ? definition.boldItalic() : bold ? definition.bold() : italic ? definition.italic() : definition.regular();
    }
    private synchronized Resource actual(String family, boolean bold, boolean italic) {
        Definition definition = DEFINITIONS.get(family);
        if (definition == null) throw new ReportException("不支持的报表字体：" + family);
        String file = filename(definition, bold, italic);
        if (file == null) return null;
        String key = key(family, bold, italic);
        if (cache.containsKey(key)) return cache.get(key);
        try {
            Path external = definition.bundled() ? null : path(file);
            if (!definition.bundled() && external == null) return null;
            byte[] bytes;
            if (external == null) {
                try (var input = new ClassPathResource("designer/fonts/" + file).getInputStream()) { bytes = input.readAllBytes(); }
                if (!DigestUtil.sha256Hex(bytes).equals(BUNDLED_FACES.get(file).sha256())) throw new ReportException("内置字体文件校验失败：" + definition.label());
            } else {
                if (Files.size(external) > 50L * 1024 * 1024) throw new ReportException("字体文件超过 50MB：" + definition.label());
                bytes = Files.readAllBytes(external);
            }
            bytes = ReportFontFile.outline(bytes);
            BaseFont font = BaseFont.createFont("report-font.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED, false, bytes, null);
            String digest = DigestUtil.sha256Hex(bytes);
            if (definition.bundled() && !digest.equals(BUNDLED_FACES.get(file).version())) throw new ReportException("内置字体版本校验失败：" + definition.label());
            Resource result = new Resource(bytes, font, bold ? 700 : 400, italic, digest);
            cache.put(key, result);
            return result;
        } catch (BusinessException ex) { throw ex; }
        catch (Exception ex) { log.error("报表字体读取或校验失败 family={}", family, ex); throw new ReportException(ResultCode.BUSINESS_RULE_VIOLATION, "字体文件读取或校验失败：" + definition.label(), ex); }
    }
    public Resource face(String family, boolean bold, boolean italic) {
        Resource regular = actual(family, false, false);
        if (regular == null) throw new ReportException("字体文件缺失，请配置字体目录：" + DEFINITIONS.get(family).label());
        Resource result = actual(family, bold, italic);
        if (result == null && bold) result = actual(family, true, false);
        if (result == null && italic) result = actual(family, false, true);
        return result == null ? regular : result;
    }
    public byte[] bytes(String family, boolean bold, boolean italic, String version) {
        Resource resource = face(family, bold, italic);
        if (version != null && !version.equals(resource.version())) throw new ReportException("字体已更新，请重新加载字体并分页");
        return resource.bytes();
    }
    public List<ReportFontInfo> catalog() {
        return DEFINITIONS.entrySet().stream().map(entry -> {
            String family = entry.getKey(); Definition definition = entry.getValue();
            List<ReportFontInfo.Face> faces = new ArrayList<>();
            String error = null;
            try {
                if (definition.bundled()) {
                    for (boolean bold : List.of(false, true)) for (boolean italic : List.of(false, true)) {
                        String file = filename(definition, bold, italic);
                        if (file == null) continue;
                        if (!new ClassPathResource("designer/fonts/" + file).exists()) { error = "内置字体文件缺失"; break; }
                        var face = BUNDLED_FACES.get(file);
                        faces.add(new ReportFontInfo.Face(face.weight(), face.italic(), face.version()));
                    }
                } else if (actual(family, false, false) == null) error = "字体文件未配置";
                else for (boolean bold : List.of(false, true)) for (boolean italic : List.of(false, true)) {
                    Resource face = actual(family, bold, italic);
                    if (face != null) faces.add(new ReportFontInfo.Face(face.weight(), face.italic(), face.version()));
                }
            } catch (BusinessException ex) { error = ex.getMessage(); }
            return new ReportFontInfo(family, definition.label(), definition.category(), error == null, error,
                    "英文".equals(definition.category()) ? LATIN_RANGE : "U+0-10FFFF", faces);
        }).toList();
    }
    public Map<String, String> versions(List<Sheet> sheets) {
        Map<String, String> versions = new LinkedHashMap<>();
        addVersion(versions, new Style());
        for (Sheet sheet : sheets) for (var cell : sheet.getCells()) addVersion(versions, cell.getStyle());
        return versions;
    }
    private void addVersion(Map<String, String> versions, Style style) {
        String family = style.getFontFamily();
        versions.computeIfAbsent(key(family, style.isBold(), style.isItalic()), ignored -> face(family, style.isBold(), style.isItalic()).version());
        versions.computeIfAbsent(key(DEFAULT, style.isBold(), style.isItalic()), ignored -> face(DEFAULT, style.isBold(), style.isItalic()).version());
    }
    public void validate(List<Sheet> sheets) {
        for (Sheet sheet : sheets) {
            for (var cell : sheet.getCells()) {
                try { runs(Objects.toString(cell.getValue(), "").replace("\r", "").replace("\n", ""), cell.getStyle()); }
                catch (BusinessException ex) { throw new ReportException("Sheet「" + sheet.getSheetName() + "」第 " + (cell.getRow() + 1) + " 行第 " + (cell.getColumn() + 1) + " 列：" + ex.getMessage()); }
            }
            for (var layer : sheet.getLayers()) if ("TEXT".equals(layer.getType())) runs(Objects.toString(layer.getText(), "").replace("\r", "").replace("\n", ""), new Style());
        }
    }
    public List<Run> runs(String text, Style style) {
        Resource primary = face(style.getFontFamily(), style.isBold(), style.isItalic());
        Resource fallback = face(DEFAULT, style.isBold(), style.isItalic());
        List<Run> result = new ArrayList<>();
        StringBuilder current = new StringBuilder(); Resource previous = null;
        for (int offset = 0; offset < text.length();) {
            int code = text.codePointAt(offset); offset += Character.charCount(code);
            boolean latin = code <= 0x24f || code >= 0x1e00 && code <= 0x1eff || code >= 0x2000 && code <= 0x206f
                    || code >= 0x20a0 && code <= 0x20cf || code >= 0x2100 && code <= 0x214f;
            Resource selected = (!"英文".equals(DEFINITIONS.get(style.getFontFamily()).category()) || latin)
                    && primary.font().charExists(code) ? primary : fallback;
            if (!selected.font().charExists(code)) throw new ReportException("报表字体缺少字符：U+" + Integer.toHexString(code).toUpperCase(Locale.ROOT));
            if (previous != null && selected != previous) { result.add(new Run(current.toString(), previous)); current.setLength(0); }
            current.appendCodePoint(code); previous = selected;
        }
        if (previous != null) result.add(new Run(current.toString(), previous));
        return result;
    }
}
