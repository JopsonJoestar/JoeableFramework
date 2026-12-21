package com.joeableframework.admin.modules.designer.export;

import com.joeableframework.admin.modules.designer.engine.ReportException;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.joeableframework.admin.modules.designer.application.ReportFiles;
import com.joeableframework.admin.modules.designer.application.ReportFonts;
import com.joeableframework.admin.modules.designer.domain.model.PageLayout;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPagination;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.*;
import com.joeableframework.admin.modules.designer.dto.record.Snapshot;
import com.joeableframework.core.exception.BusinessException;
import com.lowagie.text.Document;
import com.lowagie.text.Image;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;
import javax.imageio.ImageIO;
import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.*;
import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

@Component
public class ReportPdfExporter {
    private static final double POINTS_PER_MM = 72 / 25.4;
    private final ReportFiles files;
    private final ReportFonts fonts;

    public ReportPdfExporter(ReportFiles files, ReportFonts fonts) { this.files = files; this.fonts = fonts; }

    public void validate(Snapshot snapshot, PageLayout layout) {
        require(layout != null && Objects.equals(layout.getRunId(), snapshot.report().runId()) && layout.getPages() != null
                && !layout.getPages().isEmpty() && layout.getPages().size() <= 500, "报表分页布局无效或超过 500 页");
        Map<String, String> expectedFonts = fonts.versions(snapshot.report().sheets());
        boolean legacy = (layout.getFontVersions() == null || layout.getFontVersions().isEmpty())
                && snapshot.report().sheets().stream().flatMap(s -> s.getCells().stream()).allMatch(c -> ReportFonts.DEFAULT.equals(c.getStyle().getFontFamily()));
        require(legacy || expectedFonts.equals(layout.getFontVersions()), "报表字体版本已变化，请重新加载字体并分页");
        Set<String> seen = new HashSet<>();
        int itemCount = 0;
        Set<String> seenSheets = new HashSet<>();
        Map<String, Map<String, Cell>> allCells = new HashMap<>();
        Map<String, Map<String, Layer>> allLayers = new HashMap<>();
        for (Sheet sheet : snapshot.report().sheets()) {
            allCells.put(sheet.getSysReportSheetId(), indexCells(sheet));
            allLayers.put(sheet.getSysReportSheetId(), indexLayers(sheet));
        }
        for (PageLayout.Page page : layout.getPages()) {
            require(page != null, "分页不能为空");
            Sheet sheet = sheet(snapshot, page.getSheetId());
            ReportPagination metadata = snapshot.report().pagination().get(page.getSheetId());
            require(metadata != null && (metadata.range() != null || sheet.getPrint().isPrintBackgroundImage() && sheet.getPrint().getBackgroundFileId() != null), "布局包含无可打印内容的工作表");
            seenSheets.add(page.getSheetId());
            require(close(page.getScale(), scale(sheet, metadata.range())), "页面缩放与模板不符");
            require(close(page.getWidth(), sheet.getPrint().getWidth()) && close(page.getHeight(), sheet.getPrint().getHeight()), "布局纸张尺寸与模板不符");
            require(page.getItems() != null, "页面元素不能为空");
            Set<String> pageElements = new HashSet<>();
            for (PageLayout.Item item : page.getItems()) {
                require(item != null && item.getElementId() != null && pageElements.add(item.getElementId()), "页面元素重复或无效");
                require(finite(item.getX(), item.getY(), item.getWidth(), item.getHeight()) && item.getWidth() > 0 && item.getHeight() > 0
                        && item.getX() >= 0 && item.getY() >= 0 && item.getX() + item.getWidth() <= page.getWidth() + 0.1
                        && item.getY() + item.getHeight() <= page.getHeight() + 0.1, "页面元素坐标越界");
                Cell cell = allCells.get(page.getSheetId()).get(item.getElementId());
                Layer layer = allLayers.get(page.getSheetId()).get(item.getElementId());
                require(cell != null || layer != null, "布局引用未知元素");
                int row = cell != null ? cell.getRow() : layer.getAnchorRow();
                int column = cell != null ? cell.getColumn() : layer.getAnchorColumn();
                require(inside(metadata.range(), row, column), "布局元素超出指定打印范围");
                String key = page.getSheetId() + ":" + item.getElementId();
                require(seen.add(key) || metadata.dynamicMerges().stream().anyMatch(m->m.elementId().equals(item.getElementId())) || row < metadata.range().getStartRow() + sheet.getPrint().getRepeatHeaderRows(), "普通元素不能重复出现在不同页面");
                require(item.getLines() != null && item.getLines().size() <= 2000, "文字分行配置无效");
                String original = cell != null ? Objects.toString(cell.getValue(), "") : Objects.toString(layer.getText(), "");
                if (cell != null || "TEXT".equals(layer.getType())) {
                    require(String.join("", item.getLines()).equals(original.replace("\r", "").replace("\n", "")), "布局文字与可信运行结果不符");
                    require(item.getImage() == null, "文字元素不能提交图像");
                    try { fonts.runs(original.replace("\r", "").replace("\n", ""), cell == null ? new Style() : cell.getStyle()); }
                    catch (BusinessException ex) { throw new ReportException("Sheet「" + sheet.getSheetName() + "」元素 " + item.getElementId() + "：" + ex.getMessage()); }
                } else if ("CHART".equals(layer.getType())) {
                    require(item.getImage() != null, "图表尚未生成图像");
                    chartImage(item.getImage());
                } else require(item.getImage() == null, "非图表图层只能使用服务端资源");
                require(++itemCount <= 150000, "布局元素数量超过安全上限");
            }
        }
        for (Sheet sheet : snapshot.report().sheets()) {
            ReportPagination metadata = snapshot.report().pagination().get(sheet.getSysReportSheetId());
            require(metadata != null, "运行快照缺少打印元数据，请重新运行");
            if (metadata.range() == null && (!sheet.getPrint().isPrintBackgroundImage() || sheet.getPrint().getBackgroundFileId() == null)) continue;
            require(seenSheets.contains(sheet.getSysReportSheetId()), "布局缺少 Sheet");
            for (Cell cell : sheet.getCells()) {
                if (covered(sheet, cell) || !inside(metadata.range(), cell.getRow(), cell.getColumn())) continue;
                require(seen.contains(sheet.getSysReportSheetId() + ":" + cell.getId()), "布局缺少单元格：" + cell.getId());
            }
            for (Layer layer : sheet.getLayers()) if (inside(metadata.range(), layer.getAnchorRow(), layer.getAnchorColumn())) require(seen.contains(sheet.getSysReportSheetId() + ":" + layer.getId()), "布局缺少图层：" + layer.getId());
            validatePagination(sheet, metadata, layout);
            validateDynamic(sheet,metadata,layout);
        }
    }

    public byte[] export(Snapshot snapshot, PageLayout layout) {
        validate(snapshot, layout);
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            Document document = new Document();
            PdfWriter writer = PdfWriter.getInstance(document, output);
            writer.setCloseStream(false);
            document.addTitle(snapshot.report().reportName());
            document.open();
            Map<String, Long> totals = new HashMap<>();
            layout.getPages().forEach(page -> totals.merge(page.getSheetId(), 1L, Long::sum));
            Map<String, Integer> current = new HashMap<>();
            for (PageLayout.Page page : layout.getPages()) {
                Sheet sheet = sheet(snapshot, page.getSheetId());
                document.setPageSize(new Rectangle(pt(page.getWidth()), pt(page.getHeight())));
                document.newPage();
                PdfContentByte canvas = writer.getDirectContent();
                if (sheet.getPrint().isPrintBackgroundImage() && sheet.getPrint().getBackgroundFileId() != null) {
                    image(canvas, files.read(snapshot.definition(), sheet.getPrint().getBackgroundFileId()), 0, 0, page.getWidth(), page.getHeight(), page.getHeight());
                }
                Map<String, Cell> cells = indexCells(sheet);
                Map<String, Layer> layers = indexLayers(sheet);
                for (PageLayout.Item item : page.getItems()) {
                    Cell cell = cells.get(item.getElementId());
                    if (cell != null) {
                        canvas.setColorFill(Color.decode(cell.getStyle().getBackground()));
                        canvas.rectangle(pt(item.getX()), pt(page.getHeight() - item.getY() - item.getHeight()), pt(item.getWidth()), pt(item.getHeight()));
                        canvas.fill();
                    }
                }
                gridBorders(canvas, page, cells);
                for (PageLayout.Item item : page.getItems()) {
                    Cell cell = cells.get(item.getElementId());
                    if (cell != null) { if(cell.getDiagonal()!=null) diagonal(canvas,item,cell,page.getHeight(),page.getScale()); else text(canvas, item, cell.getStyle(), page.getHeight(), page.getScale(), false); continue; }
                    Layer layer = layers.get(item.getElementId());
                    switch (layer.getType()) {
                        case "TEXT" -> text(canvas, item, new Style(), page.getHeight(), page.getScale(), true);
                        case "IMAGE" -> image(canvas, files.read(snapshot.definition(), layer.getFileId()), item.getX(), item.getY(), item.getWidth(), item.getHeight(), page.getHeight(), layer.getImageFit());
                        case "BARCODE" -> barcode(canvas, layer, item, page.getHeight());
                        case "CHART" -> image(canvas, chartImage(item.getImage()), item.getX(), item.getY(), item.getWidth(), item.getHeight(), page.getHeight());
                        default -> throw new ReportException("未知输出图层");
                    }
                }
                int number = current.merge(page.getSheetId(), 1, Integer::sum);
                marginText(canvas, sheet.getPrint().getHeader(), number, totals.get(page.getSheetId()), page.getWidth() / 2,
                        sheet.getPrint().getMarginTop() / 2, page.getHeight());
                marginText(canvas, sheet.getPrint().getFooter(), number, totals.get(page.getSheetId()), page.getWidth() / 2,
                        page.getHeight() - sheet.getPrint().getMarginBottom() / 2, page.getHeight());
            }
            document.close();
            return output.toByteArray();
        } catch (BusinessException ex) { throw ex; }
        catch (Exception ex) { throw new IllegalStateException("报表 PDF 导出失败", ex); }
    }

    public static boolean covered(Sheet sheet, Cell cell) {
        return sheet.getMerges().stream().anyMatch(m -> cell.getRow() >= m.getStartRow() && cell.getRow() <= m.getEndRow()
                && cell.getColumn() >= m.getStartColumn() && cell.getColumn() <= m.getEndColumn()
                && (cell.getRow() != m.getStartRow() || cell.getColumn() != m.getStartColumn()));
    }

    private record Edge(double x1, double y1, double x2, double y2, BorderLine line) { }
    private static float lineWidth(String style) {
        return switch (style) { case "medium" -> 0.75f; case "thick" -> 1.5f; case "dashed", "dotted" -> 0.5f; default -> 0.35f; };
    }
    private static Map<String, BorderLine> borders(Style style) {
        if (style.getBorders() != null) return style.getBorders();
        if (!style.isBorder()) return Map.of();
        BorderLine line = new BorderLine();
        return Map.of("top", line, "right", line, "bottom", line, "left", line);
    }
    private void gridBorders(PdfContentByte canvas, PageLayout.Page page, Map<String, Cell> cells) {
        Map<String, Edge> edges = new LinkedHashMap<>();
        for (PageLayout.Item item : page.getItems()) {
            Cell cell = cells.get(item.getElementId());
            if (cell == null) continue;
            double x = item.getX(), y = item.getY(), right = x + item.getWidth(), bottom = y + item.getHeight();
            borders(cell.getStyle()).forEach((side, line) -> {
                Edge edge = switch (side) {
                    case "top" -> new Edge(x, y, right, y, line);
                    case "right" -> new Edge(right, y, right, bottom, line);
                    case "bottom" -> new Edge(x, bottom, right, bottom, line);
                    default -> new Edge(x, y, x, bottom, line);
                };
                String key = Math.round(edge.x1 * 1000000) + ":" + Math.round(edge.y1 * 1000000) + ":" + Math.round(edge.x2 * 1000000) + ":" + Math.round(edge.y2 * 1000000);
                Edge old = edges.get(key);
                if (old == null || lineWidth(old.line.getStyle()) <= lineWidth(line.getStyle())) edges.put(key, edge);
            });
        }
        canvas.saveState();
        for (Edge edge : edges.values()) {
            BorderLine line = edge.line;
            float scale = (float) page.getScale();
            canvas.setColorStroke(Color.decode(line.getColor())); canvas.setLineWidth(lineWidth(line.getStyle()) * scale);
            if ("dashed".equals(line.getStyle())) canvas.setLineDash(3 * scale, 2 * scale, 0);
            else if ("dotted".equals(line.getStyle())) canvas.setLineDash(scale, 2 * scale, 0);
            else canvas.setLineDash(0);
            float offset = "double".equals(line.getStyle()) ? 0.65f * scale : 0;
            boolean vertical = edge.x1 == edge.x2;
            canvas.moveTo(pt(edge.x1) - (vertical ? offset : 0), pt(page.getHeight() - edge.y1) - (vertical ? 0 : offset));
            canvas.lineTo(pt(edge.x2) - (vertical ? offset : 0), pt(page.getHeight() - edge.y2) - (vertical ? 0 : offset)); canvas.stroke();
            if (offset != 0) {
                canvas.moveTo(pt(edge.x1) + (vertical ? offset : 0), pt(page.getHeight() - edge.y1) + (vertical ? 0 : offset));
                canvas.lineTo(pt(edge.x2) + (vertical ? offset : 0), pt(page.getHeight() - edge.y2) + (vertical ? 0 : offset)); canvas.stroke();
            }
        }
        canvas.restoreState();
    }
    private void text(PdfContentByte canvas, PageLayout.Item item, Style style, double pageHeight, double scale, boolean background) throws IOException {
        float x = pt(item.getX()), y = pt(pageHeight - item.getY() - item.getHeight());
        float width = pt(item.getWidth()), height = pt(item.getHeight());
        canvas.saveState();
        if (background) {
            canvas.setColorFill(Color.decode(style.getBackground()));
            canvas.rectangle(x, y, width, height); canvas.fill();
        }
        canvas.rectangle(x, y, width, height); canvas.clip(); canvas.newPath();
        float size = (float) (style.getFontSize() * scale), leading = size * 1.3f;
        float total = leading * item.getLines().size();
        float top = switch (style.getVerticalAlign()) {
            case "top" -> y + height - 2;
            case "bottom" -> y + total + 1;
            default -> y + (height + total) / 2;
        };
        canvas.setColorFill(Color.decode(style.getColor()));
        canvas.setColorStroke(Color.decode(style.getColor())); canvas.setLineWidth((float) (0.5 * scale)); canvas.setLineDash(0);
        for (int i = 0; i < item.getLines().size(); i++) {
            String line = item.getLines().get(i);
            var runs = fonts.runs(line, style);
            float textWidth = (float) runs.stream().mapToDouble(run -> run.face().font().getWidthPoint(run.text(), size)).sum();
            float left = switch (style.getAlign()) {
                case "right" -> x + width - textWidth - 2;
                case "center" -> x + (width - textWidth) / 2;
                default -> x + 2;
            };
            float baseline = top - size - leading * i;
            float cursor = left;
            for (var run : runs) {
                boolean simulatedBold = style.isBold() && run.face().weight() != 700;
                canvas.setLineWidth(size / 30);
                canvas.beginText(); canvas.setFontAndSize(run.face().font(), size);
                canvas.setTextRenderingMode(simulatedBold ? PdfContentByte.TEXT_RENDER_MODE_FILL_STROKE : PdfContentByte.TEXT_RENDER_MODE_FILL);
                canvas.setTextMatrix(1, 0, style.isItalic() && !run.face().italic() ? 0.21256f : 0, 1, cursor, baseline);
                canvas.showText(run.text()); canvas.setTextRenderingMode(PdfContentByte.TEXT_RENDER_MODE_FILL); canvas.endText();
                cursor += run.face().font().getWidthPoint(run.text(), size);
            }
            canvas.setLineWidth((float) (0.5 * scale));
            if (style.isUnderline()) { canvas.moveTo(left, baseline - 1); canvas.lineTo(left + textWidth, baseline - 1); canvas.stroke(); }
            if (style.isStrike()) { canvas.moveTo(left, baseline + size * 0.3f); canvas.lineTo(left + textWidth, baseline + size * 0.3f); canvas.stroke(); }
        }
        canvas.restoreState();
    }
    private void marginText(PdfContentByte canvas, String pattern, int page, long pages, double x, double y, double height) throws IOException {
        if (pattern == null || pattern.isBlank()) return;
        String text = pattern.replace("{page}", Integer.toString(page)).replace("{pages}", Long.toString(pages));
        BaseFont font = fonts.face(ReportFonts.DEFAULT, false, false).font();
        canvas.beginText(); canvas.setColorFill(Color.DARK_GRAY); canvas.setFontAndSize(font, 9);
        canvas.setTextMatrix(pt(x) - font.getWidthPoint(text, 9) / 2, pt(height - y) - 3); canvas.showText(text); canvas.endText();
    }
    private void image(PdfContentByte canvas, byte[] bytes, double x, double y, double width, double height, double pageHeight) throws Exception {
        image(canvas,bytes,x,y,width,height,pageHeight,"STRETCH");
    }
    private void image(PdfContentByte canvas, byte[] bytes, double x, double y, double width, double height, double pageHeight, String fit) throws Exception {
        Image image = Image.getInstance(bytes);
        canvas.saveState(); canvas.rectangle(pt(x),pt(pageHeight-y-height),pt(width),pt(height));canvas.clip();canvas.newPath();
        if(!"STRETCH".equals(fit)) {
            double scale="COVER".equals(fit)?Math.max(width/image.getWidth(),height/image.getHeight()):Math.min(width/image.getWidth(),height/image.getHeight());
            double w=image.getWidth()*scale,h=image.getHeight()*scale;x+=(width-w)/2;y+=(height-h)/2;width=w;height=h;
        }
        image.scaleAbsolute(pt(width), pt(height)); image.setAbsolutePosition(pt(x), pt(pageHeight - y - height)); canvas.addImage(image);canvas.restoreState();
    }
    private void barcode(PdfContentByte canvas, Layer layer, PageLayout.Item item, double pageHeight) throws Exception {
        var matrix = new MultiFormatWriter().encode(layer.getText(), BarcodeFormat.valueOf(layer.getBarcodeFormat()), 1, 1,
                Map.of(EncodeHintType.CHARACTER_SET, "UTF-8", EncodeHintType.MARGIN, 4));
        double dx = item.getWidth() / matrix.getWidth(), dy = item.getHeight() / matrix.getHeight();
        double startX=item.getX(),startY=item.getY();
        if("QR_CODE".equals(layer.getBarcodeFormat())) { dx=dy=Math.min(dx,dy);startX+=(item.getWidth()-matrix.getWidth()*dx)/2;startY+=(item.getHeight()-matrix.getHeight()*dy)/2; }
        canvas.setColorFill(Color.WHITE); canvas.rectangle(pt(item.getX()), pt(pageHeight - item.getY() - item.getHeight()), pt(item.getWidth()), pt(item.getHeight())); canvas.fill();
        canvas.setColorFill(Color.BLACK);
        for (int y = 0; y < matrix.getHeight(); y++) for (int x = 0; x < matrix.getWidth(); x++) if (matrix.get(x, y)) {
            canvas.rectangle(pt(startX + x * dx), pt(pageHeight - startY - (y + 1) * dy), pt(dx), pt(dy));
        }
        canvas.fill();
    }

    private byte[] chartImage(String value) {
        // shortcut: 图表位图由浏览器生成，需防伪凭证时改为服务端图表渲染。
        require(value.startsWith("data:image/png;base64,") && value.length() <= 6 * 1024 * 1024, "图表图像格式或大小无效");
        byte[] bytes;
        try { bytes = Base64.getDecoder().decode(value.substring(22)); }
        catch (IllegalArgumentException ex) { throw new ReportException("图表图像编码无效", ex); }
        try (var input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(input);
            require(readers.hasNext(), "图表图像无法解析");
            var reader = readers.next();
            try {
                reader.setInput(input);
                int width = reader.getWidth(0), height = reader.getHeight(0);
                require("png".equalsIgnoreCase(reader.getFormatName()) && width <= 4096 && height <= 4096
                        && (long) width * height <= 16000000, "图表图像尺寸超限");
            } finally { reader.dispose(); }
        } catch (IOException ex) { throw new ReportException("图表图像无法解析", ex); }
        return bytes;
    }
    private static Sheet sheet(Snapshot snapshot, String id) {
        return snapshot.report().sheets().stream().filter(s -> s.getSysReportSheetId().equals(id)).findFirst()
                .orElseThrow(() -> new ReportException("布局引用未知 Sheet"));
    }
    private static Map<String, Cell> indexCells(Sheet sheet) {
        Map<String, Cell> map = new HashMap<>(); sheet.getCells().forEach(cell -> map.put(cell.getId(), cell)); return map;
    }
    private static Map<String, Layer> indexLayers(Sheet sheet) {
        Map<String, Layer> map = new HashMap<>(); sheet.getLayers().forEach(layer -> map.put(layer.getId(), layer)); return map;
    }
    private static boolean inside(Merge range, int row, int column) {
        return range != null && row >= range.getStartRow() && row <= range.getEndRow() && column >= range.getStartColumn() && column <= range.getEndColumn();
    }
    private static void validatePagination(Sheet sheet, ReportPagination metadata, PageLayout layout) {
        if (metadata.range() == null) return;
        Map<String, Cell> cells = new HashMap<>(indexCells(sheet));
        metadata.dynamicMerges().forEach(m->cells.remove(m.elementId()));
        Map<String, Layer> layers = indexLayers(sheet);
        NavigableMap<Integer, List<Cell>> rows = new TreeMap<>();
        for (Cell cell : sheet.getCells()) if (inside(metadata.range(), cell.getRow(), cell.getColumn()) && !covered(sheet, cell))
            rows.computeIfAbsent(cell.getRow(), ignored -> new ArrayList<>()).add(cell);
        Map<Integer, Double> heights = new HashMap<>(sheet.getRowHeights());
        int headerEnd = metadata.range().getStartRow() + sheet.getPrint().getRepeatHeaderRows();
        var pages = layout.getPages().stream().filter(p -> sheet.getSysReportSheetId().equals(p.getSheetId())).toList();
        Map<Integer,Integer> lastBodyPages = new HashMap<>();
        for (int p=0;p<pages.size();p++) for (var item : pages.get(p).getItems()) {
            Cell cell = cells.get(item.getElementId());
            if (cell != null && cell.getRow() >= headerEnd && (metadata.footerStartRow() == null || cell.getRow() < metadata.footerStartRow())) lastBodyPages.put(cell.getColumn(),p);
        }
        for (var page : pages) for (var item : page.getItems()) {
            Cell cell = cells.get(item.getElementId());
            if (cell == null || !cell.getStyle().isWrap()) continue;
            Merge merge = sheet.getMerges().stream().filter(m -> m.getStartRow() == cell.getRow() && m.getStartColumn() == cell.getColumn()).findFirst().orElse(null);
            int last = merge == null ? cell.getRow() : merge.getEndRow();
            double height = item.getLines().size() * cell.getStyle().getFontSize() * 25.4 / 72 * 1.3 + 1.5;
            double current = 0; for (int r=cell.getRow();r<=last;r++) current += heights.getOrDefault(r,7.0);
            if (height > current) heights.put(last, heights.getOrDefault(last,7.0) + height-current);
        }
        for (var page : pages) {
            var body = page.getItems().stream().map(i -> cells.get(i.getElementId())).filter(Objects::nonNull)
                    .filter(c -> c.getRow() >= headerEnd && (metadata.footerStartRow() == null || c.getRow() < metadata.footerStartRow())).toList();
            for (int point : metadata.breakBeforeRows()) require(body.stream().noneMatch(c -> c.getRow() < point)
                    || body.stream().noneMatch(c -> c.getRow() >= point), "布局跨越指定分页点");
            NavigableSet<Integer> bodyRows = new TreeSet<>(); body.forEach(c -> bodyRows.add(c.getRow()));
            Set<String> pageIds = new HashSet<>(); page.getItems().forEach(i -> pageIds.add(i.getElementId()));
            for (var block : metadata.blocks()) {
                if (block.startColumn() > metadata.range().getEndColumn() || block.endColumn() < metadata.range().getStartColumn()) continue;
                Integer candidate = bodyRows.ceiling(block.startRow());
                if (candidate == null || candidate > block.endRow()) continue;
                int minColumn = page.getItems().stream().map(i -> cells.get(i.getElementId())).filter(Objects::nonNull).mapToInt(Cell::getColumn).min().orElse(0);
                int maxColumn = page.getItems().stream().map(i -> cells.get(i.getElementId())).filter(Objects::nonNull).mapToInt(Cell::getColumn).max().orElse(0);
                for (var group : rows.subMap(block.startRow(), true, block.endRow(), true).values()) for (Cell cell : group)
                    if (cell.getColumn() >= Math.max(minColumn, block.startColumn()) && cell.getColumn() <= Math.min(maxColumn, block.endColumn())) require(pageIds.contains(cell.getId()), "布局截断了完整明细或分组边界");
            }
            if (metadata.footerStartRow() != null) for (var item : page.getItems()) {
                Cell cell = cells.get(item.getElementId()); Layer layer = layers.get(item.getElementId());
                if(cell==null&&layer==null)continue;
                int row = cell != null ? cell.getRow() : layer.getAnchorRow();
                if (row < metadata.footerStartRow()) continue;
                double remaining = 0; for (int r=row;r<=metadata.range().getEndRow();r++) remaining += heights.getOrDefault(r,7.0);
                double expected = page.getHeight() - sheet.getPrint().getMarginBottom() - remaining * page.getScale()
                        + (layer == null ? 0 : layer.getOffsetY() * page.getScale());
                require(close(item.getY(), expected), "固定表尾位置无效");
                int column = cell != null ? cell.getColumn() : layer.getAnchorColumn();
                int lastColumn = column;
                if (cell != null) lastColumn = sheet.getMerges().stream().filter(m -> m.getStartRow()==row && m.getStartColumn()==column).mapToInt(Merge::getEndColumn).findFirst().orElse(column);
                for (int c=column;c<=lastColumn;c++) require(pages.indexOf(page) >= lastBodyPages.getOrDefault(c,-1), "固定表尾必须位于当前列分段的末页");
            }
        }
    }
    private static void validateDynamic(Sheet sheet,ReportPagination metadata,PageLayout layout) {
        record Fragment(PageLayout.Page page,PageLayout.Item item) {}
        Map<String,Cell> cells=indexCells(sheet);Map<String,Merge> staticMerges=new HashMap<>();
        sheet.getMerges().forEach(m->staticMerges.put(m.getStartRow()+":"+m.getStartColumn(),m));
        Set<String> ids=new HashSet<>();metadata.dynamicMerges().forEach(m->require(ids.add(m.elementId()),"动态合并标识重复"));
        Map<String,List<Fragment>> fragments=new HashMap<>();Map<Integer,Double> heights=new HashMap<>(sheet.getRowHeights());
        for(var page:layout.getPages())if(page.getSheetId().equals(sheet.getSysReportSheetId()))for(var item:page.getItems()) {
            if(ids.contains(item.getElementId()))fragments.computeIfAbsent(item.getElementId(),key->new ArrayList<>()).add(new Fragment(page,item));
            else require(item.getFragmentStartRow()==null&&item.getFragmentEndRow()==null,"普通元素不能携带分页片段");
            Cell cell=cells.get(item.getElementId());if(cell==null||!cell.getStyle().isWrap())continue;
            Merge merge=staticMerges.get(cell.getRow()+":"+cell.getColumn());int last=merge==null?cell.getRow():merge.getEndRow();
            double current=0;for(int r=cell.getRow();r<=last;r++)current+=heights.getOrDefault(r,7.0);
            double height=item.getLines().size()*cell.getStyle().getFontSize()*25.4/72*1.3+1.5;
            if(height>current)heights.put(last,heights.getOrDefault(last,7.0)+height-current);
        }
        int[] changes=new int[sheet.getRowCount()+1];
        for(var block:metadata.blocks())if(block.endRow()>block.startRow()){changes[block.startRow()+1]++;changes[block.endRow()+1]--;}
        boolean[] protectedCuts=new boolean[changes.length];int active=0;double[] cumulative=new double[changes.length];
        for(int r=0;r<sheet.getRowCount();r++){active+=changes[r];protectedCuts[r]=active>0;cumulative[r+1]=cumulative[r]+heights.getOrDefault(r,7.0);}
        NavigableSet<Integer> breaks=new TreeSet<>(metadata.breakBeforeRows());
        for(var merge:metadata.dynamicMerges()) {
            if(!inside(metadata.range(),merge.startRow(),merge.startColumn()))continue;
            int next=merge.startRow();
            for(var fragment:fragments.getOrDefault(merge.elementId(),List.of())) {
                var item=fragment.item();var page=fragment.page();Integer start=item.getFragmentStartRow(),end=item.getFragmentEndRow();
                require(start!=null&&end!=null&&start==next&&end>=start&&end<=merge.endRow(),"动态合并分页片段缺失、重叠或顺序无效");
                require(!protectedCuts[start]&&!protectedCuts[end+1],"动态合并不能截断明细记录");
                Integer point=breaks.higher(start);require(point==null||point>end,"动态合并不能跨越指定分页点");
                double width=0;for(int c=merge.startColumn();c<=merge.endColumn();c++)width+=sheet.getColumnWidths().getOrDefault(c,22.0);
                require(close(item.getWidth(),width*page.getScale())&&close(item.getHeight(),(cumulative[end+1]-cumulative[start])*page.getScale()),"动态合并片段尺寸与可信运行结果不符");
                int header=metadata.range().getStartRow()+sheet.getPrint().getRepeatHeaderRows();
                double top=sheet.getPrint().getMarginTop()+(cumulative[header]-cumulative[metadata.range().getStartRow()])*page.getScale();
                require(item.getY()+0.01>=top&&item.getY()+item.getHeight()<=page.getHeight()-sheet.getPrint().getMarginBottom()+0.01,"动态合并片段超出内容边界");
                next=end+1;
            }
            require(next==merge.endRow()+1,"布局缺少动态合并片段");
        }
    }
    private void diagonal(PdfContentByte canvas,PageLayout.Item item,Cell cell,double height,double scale) throws IOException {
        Diagonal diagonal=cell.getDiagonal();double x=item.getX(),y=item.getY(),w=item.getWidth(),h=item.getHeight();
        canvas.saveState();canvas.rectangle(pt(x),pt(height-y-h),pt(w),pt(h));canvas.clip();canvas.newPath();
        var edges=borders(cell.getStyle());BorderLine fallback=new BorderLine();fallback.setColor(cell.getStyle().getColor());BorderLine line=List.of("top","right","bottom","left").stream().map(edges::get).filter(Objects::nonNull).findFirst().orElse(fallback);
        canvas.setColorStroke(Color.decode(line.getColor()));double weight=switch(line.getStyle()){case "medium"->0.75;case "thick"->1.5;case "dashed","dotted"->0.5;default->0.35;};canvas.setLineWidth((float)(weight*scale));
        if("dashed".equals(line.getStyle()))canvas.setLineDash((float)(3*scale),(float)(2*scale),0);else if("dotted".equals(line.getStyle()))canvas.setLineDash((float)scale,(float)(2*scale),0);else canvas.setLineDash(0);
        canvas.moveTo(pt(x),pt(height-y-("UP".equals(diagonal.getDirection())?h:0)));canvas.lineTo(pt(x+w),pt(height-y-("UP".equals(diagonal.getDirection())?0:h)));canvas.stroke();
        for(int index=0;index<2;index++){
            PageLayout.Item part=new PageLayout.Item();part.setX(x);part.setY(y);part.setWidth(w);part.setHeight(h);part.setLines(List.of(index==0?diagonal.getFirst():diagonal.getSecond()));
            Style style=new Style();style.setFontFamily(cell.getStyle().getFontFamily());style.setFontSize(cell.getStyle().getFontSize());style.setBold(cell.getStyle().isBold());style.setItalic(cell.getStyle().isItalic());style.setColor(cell.getStyle().getColor());
            style.setVerticalAlign(index==0?"top":"bottom");style.setAlign((index==0)=="DOWN".equals(diagonal.getDirection())?"right":"left");text(canvas,part,style,height,scale,false);
        }
        canvas.restoreState();
    }
    private static double scale(Sheet sheet, Merge range) {
        double width = 0;
        if (range == null) return sheet.getPrint().getScale();
        for (int col = range.getStartColumn(); col <= range.getEndColumn(); col++) width += sheet.getColumnWidths().getOrDefault(col, 22.0);
        PrintSettings print = sheet.getPrint();
        return print.isFitWidth() ? Math.min(print.getScale(), (print.getWidth() - print.getMarginLeft() - print.getMarginRight()) / width) : print.getScale();
    }
    private static float pt(double millimeters) { return (float) (millimeters * POINTS_PER_MM); }
    private static boolean finite(double... values) { return Arrays.stream(values).allMatch(Double::isFinite); }
    private static boolean close(double a, double b) { return Double.isFinite(a) && Math.abs(a - b) < 0.01; }
}
