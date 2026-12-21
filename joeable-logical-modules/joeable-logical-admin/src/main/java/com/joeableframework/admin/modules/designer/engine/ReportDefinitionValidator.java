package com.joeableframework.admin.modules.designer.engine;

import com.joeableframework.admin.modules.designer.application.ReportFonts;
import com.joeableframework.admin.modules.designer.domain.enums.ReportDataTypeEnum;

import com.joeableframework.admin.modules.designer.data.ReportApiDataset;

import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.*;
import com.joeableframework.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class ReportDefinitionValidator {
    public static final int MAX_CELLS = 20000;
    public static final int MAX_EXPANDED_CELLS = 100000;
    public static final int MAX_DATA_ROWS = 10000;
    private static final Set<String> TYPES = Set.of(ReportDataTypeEnum.STRING.getCode(), ReportDataTypeEnum.INTEGER.getCode(), ReportDataTypeEnum.DECIMAL.getCode(), ReportDataTypeEnum.BOOLEAN.getCode(), ReportDataTypeEnum.DATE.getCode(), ReportDataTypeEnum.DATETIME.getCode());
    private static final Set<String> PARAM_TYPES = Set.of(ReportDataTypeEnum.STRING.getCode(), ReportDataTypeEnum.INTEGER.getCode(), ReportDataTypeEnum.DECIMAL.getCode(), ReportDataTypeEnum.BOOLEAN.getCode(), ReportDataTypeEnum.DATE.getCode(), ReportDataTypeEnum.DATETIME.getCode(), ReportDataTypeEnum.STRING_ARRAY.getCode(), ReportDataTypeEnum.DECIMAL_ARRAY.getCode());
    private final ReportExpressions expressions;

    public static final class Validated {
        private final ReportDefinition definition;
        public ReportDefinition definition() { return definition; }
        private Validated(ReportDefinition definition) { this.definition = definition; }
    }

    public Validated validateForRun(ReportDefinition definition, boolean draft) {
        validate(definition, draft);
        return new Validated(definition);
    }

    public void validate(ReportDefinition definition) {
        validate(definition, false);
    }

    private void validate(ReportDefinition definition, boolean draft) {
        require(definition != null, "报表定义不能为空");
        if (!draft || definition.getSysReportId() != null || !Objects.toString(definition.getReportCode(), "").isBlank()) {
            text(definition.getReportCode(), 50, "模板编码");
        }
        text(definition.getReportName(), 100, "模板名称");
        require(definition.getReportDesc() == null || definition.getReportDesc().length() <= 500, "模板说明不能超过 500 字");
        require(definition.getSchemaVersion() == 1, "不支持的报表设计格式版本");
        require(definition.getVersion() >= 0, "模板版本无效");
        if (definition.getSysReportId() != null) id(definition.getSysReportId(), "模板");
        if (definition.getThumbnailFileId() != null) id(definition.getThumbnailFileId(), "缩略图");
        require(definition.getSheets() != null && !definition.getSheets().isEmpty()
                && definition.getSheets().size() <= 20, "模板必须包含 1 至 20 个 Sheet");
        require(definition.getDatasets() != null && definition.getDatasets().size() <= 30, "数据集数量无效");
        require(definition.getLinks() != null && definition.getLinks().size() <= 200, "关联配置数量无效");
        Set<String> ids = new HashSet<>();
        Map<String, Set<String>> datasets = new HashMap<>();
        Set<String> datasetCodes = new HashSet<>();
        for (Dataset dataset : definition.getDatasets()) {
            try {
                validateDataset(dataset, ids);
                require(datasetCodes.add(dataset.getDatasetCode()), "数据集编码重复");
                Set<String> fields = new HashSet<>();
                dataset.getFields().forEach(field -> fields.add(field.getSysReportDatasetFieldId()));
                datasets.put(dataset.getSysReportDatasetId(), fields);
            } catch (ReportValidationException ex) {
                throw ex;
            } catch (BusinessException ex) {
                throw new ReportValidationException(ex, "dataset", null, null,
                        dataset == null ? null : dataset.getSysReportDatasetId());
            }
        }
        Map<String, Link> relations = new HashMap<>();
        for (Link link : definition.getLinks()) {
            try {
                require(link != null, "关联配置不能为空");
                unique(ids, link.getSysReportLinkId(), "关联");
                text(link.getLinkName(), 100, "关联名称");
                require(link.getConfig() != null, "关联配置不能为空");
                require(link.getLinkType() != null && Set.of("URL", "REPORT_DRILL", "DATASET_RELATION").contains(link.getLinkType()), "关联类型无效");
                if ("DATASET_RELATION".equals(link.getLinkType())) {
                    Map<String, Object> config = link.getConfig();
                    requireField(datasets, Objects.toString(config.get("sourceDatasetId"), ""), Objects.toString(config.get("sourceFieldId"), ""));
                    requireField(datasets, Objects.toString(config.get("targetDatasetId"), ""), Objects.toString(config.get("targetFieldId"), ""));
                    relations.put(link.getSysReportLinkId(), link);
                } else if ("URL".equals(link.getLinkType())) {
                    String url = Objects.toString(link.getConfig().get("url"), "");
                    require(url.startsWith("https://") || url.startsWith("http://"), "外部链接仅允许 HTTP 或 HTTPS");
                    require(url.length() <= 2000, "链接地址过长");
                } else id(Objects.toString(link.getConfig().get("targetReportId"), ""), "钻取目标");
            } catch (BusinessException ex) {
                throw new ReportValidationException(ex, "links", link == null ? null : link.getSysReportSheetId(), null, null, "config", link == null ? null : link.getSysReportLinkId());
            }
        }
        int cellCount = 0;
        for (Sheet sheet : definition.getSheets()) {
            require(sheet != null, "Sheet配置不能为空");
            unique(ids, sheet.getSysReportSheetId(), "Sheet");
            text(sheet.getSheetName(), 100, "Sheet 名称");
            require(sheet.getRowCount() >= 1 && sheet.getRowCount() <= 10000 && sheet.getColumnCount() >= 1
                    && sheet.getColumnCount() <= 200, "Sheet 行列数量无效");
            require(sheet.getCells() != null && sheet.getMerges() != null && sheet.getLayers() != null
                    && sheet.getRegions() != null && sheet.getRowHeights() != null && sheet.getColumnWidths() != null, "Sheet 结构不完整");
            require(sheet.getMerges().size() <= 1000 && sheet.getRegions().size() <= 100
                    && sheet.getLayers().size() <= 200, "Sheet 配置数量超过限制");
            cellCount += sheet.getCells().size();
            Set<String> positions = new HashSet<>();
            for (Cell cell : sheet.getCells()) {
                String cellField = "value";
                try {
                    require(cell != null, "单元格配置不能为空");
                    unique(ids, cell.getId(), "单元格");
                    coordinate(sheet, cell.getRow(), cell.getColumn());
                    require(positions.add(cell.getRow() + ":" + cell.getColumn()), "单元格坐标重复");
                    require(cell.getValue() == null || cell.getValue() instanceof String || cell.getValue() instanceof Number
                            || cell.getValue() instanceof Boolean, "单元格只能保存标量");
                    if (cell.getValue() instanceof Number number) {
                        var decimal = ReportExpressions.decimal(number);
                        require(decimal.stripTrailingZeros().scale() <= 0 && decimal.abs().compareTo(new BigDecimal("9007199254740991")) <= 0,
                                "静态小数和大整数请使用文本或表达式，避免 JSON 数值精度损失");
                    }
                    require(Objects.toString(cell.getValue(), "").length() <= 10000, "单元格文字过长");
                    require(cell.getRawValue()==null,"模板不能保存运行原始值");
                    cellField = "style";
                    style(cell.getStyle());
                    cellField = "conditions";
                    require(cell.getConditions() != null && cell.getConditions().size() <= 20, "条件样式配置无效");
                    cellField = "binding";
                    if (cell.getBinding() != null) requireField(datasets, cell.getBinding().getDatasetId(), cell.getBinding().getFieldId());
                    cellField = "expression";
                    if (cell.getExpression() != null && !cell.getExpression().isBlank()) expressions.validate(cell.getExpression());
                    cellField = "conditions";
                    for (Condition condition : cell.getConditions()) {
                        require(condition != null, "条件配置不能为空");
                        expressions.validate(condition.getExpression());
                        style(condition.getStyle());
                    }
                } catch (BusinessException ex) {
                    throw new ReportValidationException(ex, "cell", sheet.getSysReportSheetId(), cell,
                            cell == null || cell.getBinding() == null ? null : cell.getBinding().getDatasetId(),
                            cellField, cell == null ? null : cell.getId());
                }
            }
            validateEditing(sheet);
            for (Map.Entry<Integer, Double> entry : sheet.getRowHeights().entrySet()) {
                require(entry.getKey() >= 0 && entry.getKey() < sheet.getRowCount(), "行高索引无效");
                dimension(entry.getValue(), 2, 500, "行高");
            }
            for (Map.Entry<Integer, Double> entry : sheet.getColumnWidths().entrySet()) {
                require(entry.getKey() >= 0 && entry.getKey() < sheet.getColumnCount(), "列宽索引无效");
                dimension(entry.getValue(), 2, 500, "列宽");
            }
            var merged = new java.util.BitSet(sheet.getRowCount() * sheet.getColumnCount());
            for (Merge merge : sheet.getMerges()) {
            require(merge != null, "合并配置不能为空");
                coordinate(sheet, merge.getStartRow(), merge.getStartColumn());
                coordinate(sheet, merge.getEndRow(), merge.getEndColumn());
                require(merge.getStartRow() <= merge.getEndRow() && merge.getStartColumn() <= merge.getEndColumn(), "合并范围无效");
                for (int row = merge.getStartRow(); row <= merge.getEndRow(); row++) {
                    int start = row * sheet.getColumnCount() + merge.getStartColumn();
                    int end = row * sheet.getColumnCount() + merge.getEndColumn() + 1;
                    int existing = merged.nextSetBit(start);
                    require(existing < 0 || existing >= end, "合并范围不能重叠");
                    merged.set(start, end);
                }
            }
            Map<String, Region> regions = new HashMap<>();
            for (Region region : sheet.getRegions()) {
                try {
                    require(region != null, "区域配置不能为空");
                    unique(ids, region.getId(), "区域");
                    coordinate(sheet, region.getStartRow(), region.getStartColumn());
                    coordinate(sheet, region.getEndRow(), region.getEndColumn());
                    require(region.getEndRow() >= region.getStartRow() && region.getEndColumn() >= region.getStartColumn(), "报表区域范围无效");
                    require(datasets.containsKey(region.getDatasetId()), "区域绑定的数据集不存在");
                    require(region.getType() != null && Set.of("DETAIL", "GROUP", "CROSSTAB").contains(region.getType()), "区域类型无效");
                    require(region.getDirection() != null && Set.of("ROWS", "COLUMNS").contains(region.getDirection()), "区域展开方向无效");
                    require(region.getHeaderRows() >= 0 && region.getFooterRows() >= 0
                            && region.getHeaderRows() + region.getFooterRows() < region.getEndRow() - region.getStartRow() + 1, "区域头尾行配置无效");
                    require(region.getGroupFieldIds() != null, "分组字段配置无效");
                    if ("GROUP".equals(region.getType())) {
                        require(!region.getGroupFieldIds().isEmpty() && "ROWS".equals(region.getDirection()), "分组区域需要分组字段并纵向展开");
                        region.getGroupFieldIds().forEach(f -> requireField(datasets, region.getDatasetId(), f));
                    }
                    if ("CROSSTAB".equals(region.getType())) {
                        requireField(datasets, region.getDatasetId(), region.getRowFieldId());
                        requireField(datasets, region.getDatasetId(), region.getColumnFieldId());
                        requireField(datasets, region.getDatasetId(), region.getValueFieldId());
                        require(region.getAggregate() != null && Set.of("SUM", "COUNT", "AVG", "MIN", "MAX").contains(region.getAggregate()), "交叉表汇总类型无效");
                    }
                    regions.put(region.getId(), region);
                } catch (BusinessException ex) {
                    throw new ReportValidationException(ex, "regions", sheet.getSysReportSheetId(), null, region == null ? null : region.getDatasetId(), "range", region == null ? null : region.getId());
                }
            }
            Map<String, java.util.TreeMap<Integer, Region>> ranges = new HashMap<>();
            for (Region region : sheet.getRegions()) {
                try {
                    require(region != null, "区域配置不能为空");
                    Set<String> ancestors = new HashSet<>();
                    Region child = region;
                    while (child.getParentId() != null && !child.getParentId().isBlank()) {
                        require(ancestors.add(child.getParentId()), "区域父子关系存在循环");
                        Region parent = regions.get(child.getParentId());
                        require(parent != null && parent != child && parent.getStartRow() <= child.getStartRow()
                                && parent.getEndRow() >= child.getEndRow() && parent.getStartColumn() <= child.getStartColumn()
                                && parent.getEndColumn() >= child.getEndColumn(), "子区域必须包含在父区域内");
                        require(parent.getStartRow() < child.getStartRow() || parent.getEndRow() > child.getEndRow(), "父子区域不能占用相同行范围");
                        require(child.getRelationId() != null && relations.containsKey(child.getRelationId()), "子区域必须配置数据集关联");
                        Link relation = relations.get(child.getRelationId());
                        require(Objects.equals(relation.getConfig().get("sourceDatasetId"), parent.getDatasetId())
                                && Objects.equals(relation.getConfig().get("targetDatasetId"), child.getDatasetId()), "主子数据集关联归属不符");
                        require(child.getStartRow() >= parent.getStartRow() + parent.getHeaderRows() && child.getEndRow() <= parent.getEndRow() - parent.getFooterRows(), "子区域必须位于父区域的明细范围");
                        child = parent;
                    }
                    var siblings = ranges.computeIfAbsent(parent(region.getParentId()), ignored -> new java.util.TreeMap<>());
                boolean columns = "COLUMNS".equals(region.getDirection());
                int start = columns ? region.getStartColumn() : region.getStartRow();
                int end = columns ? region.getEndColumn() : region.getEndRow();
                if (!siblings.isEmpty()) {
                    require(region.getDirection().equals(siblings.firstEntry().getValue().getDirection()),
                            "同级区域必须采用相同展开方向，可使用嵌套区域切换方向");
                    var previous = siblings.floorEntry(end);
                    require(previous == null || (columns ? previous.getValue().getEndColumn() : previous.getValue().getEndRow()) < start,
                            "同级展开区域不能占用相同的展开行或列");
                }
                siblings.put(start, region);

                } catch (BusinessException ex) {
                    throw new ReportValidationException(ex, "regions", sheet.getSysReportSheetId(), null, region == null ? null : region.getDatasetId(), "range", region == null ? null : region.getId());
                }
            }
            for (Layer layer : sheet.getLayers()) {
                try {
                    require(layer != null, "图层配置不能为空");
                    require(layer.getImageFit()!=null&&Set.of("CONTAIN","COVER","STRETCH").contains(layer.getImageFit()), "图片适配模式无效");
                    unique(ids, layer.getId(), "图层");
                    coordinate(sheet, layer.getAnchorRow(), layer.getAnchorColumn());
                    require(layer.getType() != null && Set.of("TEXT", "IMAGE", "CHART", "BARCODE").contains(layer.getType()), "图层类型无效");
                    dimension(layer.getWidth(), 1, 1000, "图层宽度");
                    dimension(layer.getHeight(), 1, 1000, "图层高度");
                    dimension(layer.getOffsetX(), -1000, 1000, "图层偏移");
                    dimension(layer.getOffsetY(), -1000, 1000, "图层偏移");
                    require(layer.getImage() == null && layer.getChartData() != null && layer.getChartData().isEmpty(), "模板不能保存运行图像或业务数据");
                    if (layer.getExpression() != null && !layer.getExpression().isBlank()) expressions.validate(layer.getExpression());
                    if ("IMAGE".equals(layer.getType())) id(layer.getFileId(), "图片");
                    if ("CHART".equals(layer.getType())) {
                        requireField(datasets, layer.getDatasetId(), layer.getCategoryFieldId());
                        requireField(datasets, layer.getDatasetId(), layer.getValueFieldId());
                        require(layer.getChartType() != null && Set.of("bar", "line", "pie").contains(layer.getChartType()), "图表类型无效");
                    }
                    if ("BARCODE".equals(layer.getType())) require(layer.getBarcodeFormat() != null && Set.of("QR_CODE", "CODE_128", "EAN_13").contains(layer.getBarcodeFormat()), "条码格式无效");
                } catch (BusinessException ex) {
                    throw new ReportValidationException(ex, "layers", sheet.getSysReportSheetId(), null, layer == null ? null : layer.getDatasetId(), "config", layer == null ? null : layer.getId());
                }
            }
            for (Merge merge : sheet.getMerges()) for (Region region : sheet.getRegions()) {
                try {
                    boolean intersects = merge.getStartRow() <= region.getEndRow() && merge.getEndRow() >= region.getStartRow()
                            && merge.getStartColumn() <= region.getEndColumn() && merge.getEndColumn() >= region.getStartColumn();
                    require(!intersects || merge.getStartRow() >= region.getStartRow() && merge.getEndRow() <= region.getEndRow()
                            && merge.getStartColumn() >= region.getStartColumn() && merge.getEndColumn() <= region.getEndColumn(), "合并范围不能跨越报表区域边界");
                    if (intersects && "GROUP".equals(region.getType())) {
                        int detailStart = region.getStartRow() + region.getHeaderRows(), footerStart = region.getEndRow() - region.getFooterRows() + 1;
                        require(!(merge.getStartRow() < detailStart && merge.getEndRow() >= detailStart)
                                && !(merge.getStartRow() < footerStart && merge.getEndRow() >= footerStart), "合并范围不能跨越分组头、明细与组尾边界");
                    }
                } catch (BusinessException ex) {
                    throw new ReportValidationException(ex, "regions", sheet.getSysReportSheetId(), null, region == null ? null : region.getDatasetId(), "range", region == null ? null : region.getId());
                }
            }
            String printField = "paper";
            try {
                PrintSettings print = sheet.getPrint();
                require(print != null, "打印配置不能为空");
                printRules(sheet);
                dimension(print.getWidth(), 20, 1000, "纸张宽度");
                dimension(print.getHeight(), 20, 1000, "纸张高度");
                printField = "scale";
                dimension(print.getScale(), 0.1, 2, "打印缩放");
                printField = "margin";
                for (double margin : new double[]{print.getMarginTop(), print.getMarginRight(), print.getMarginBottom(), print.getMarginLeft()}) dimension(margin, 0, 100, "页边距");
                require(print.getMarginTop() + print.getMarginBottom() < print.getHeight() - 10
                        && print.getMarginLeft() + print.getMarginRight() < print.getWidth() - 10, "页边距超过纸张可用范围");
                printField = "repeat";
                require(print.getRepeatHeaderRows() >= 0 && print.getRepeatHeaderRows() <= sheet.getRowCount(), "重复表头行数无效");
                printField = "decoration";
                require((print.getHeader() == null || print.getHeader().length() <= 500) && (print.getFooter() == null || print.getFooter().length() <= 500), "页眉页脚不能超过 500 字");
                printField = "background";
                if (print.getBackgroundFileId() != null) id(print.getBackgroundFileId(), "背景");
            } catch (ReportValidationException ex) {
                throw ex;
            } catch (BusinessException ex) {
                throw new ReportValidationException(ex, "print", sheet.getSysReportSheetId(), null, null, printField, null);
            }
        }
        require(cellCount <= MAX_CELLS, "模板单元格数量超过限制");
        for (Link link : definition.getLinks()) {
            try {
                require(link != null, "关联配置不能为空");
                if (!"DATASET_RELATION".equals(link.getLinkType())) {
                    require(definition.getSheets().stream().anyMatch(s -> s.getSysReportSheetId().equals(link.getSysReportSheetId())
                            && (s.getCells().stream().anyMatch(c -> c.getId().equals(link.getSourceKey()))
                            || s.getLayers().stream().anyMatch(l -> l.getId().equals(link.getSourceKey()))
                            || s.getRegions().stream().anyMatch(r -> r.getId().equals(link.getSourceKey())))), "交互关联的来源不存在");
                }
            } catch (BusinessException ex) {
                throw new ReportValidationException(ex, "links", link == null ? null : link.getSysReportSheetId(), null, null, "config", link == null ? null : link.getSysReportLinkId());
            }
        }
    }

    private static void printRules(Sheet sheet) {
        PrintSettings print = sheet.getPrint();
            String field = "range";
            try {
            require(Set.of("AUTO", "MANUAL").contains(Objects.toString(print.getRangeMode(), "")), "打印范围模式无效");
            Merge area = "MANUAL".equals(print.getRangeMode()) ? print.getRange() : null;
            if ("MANUAL".equals(print.getRangeMode())) require(area != null, "请设置打印范围");
            if (area != null) {
                range(area, sheet);
                for (Merge merge : sheet.getMerges()) require(!intersects(area, merge) || encloses(area, merge), "打印范围不能截断合并单元格");
                for (Region region : sheet.getRegions()) require(!intersects(area, bounds(region)) || encloses(area, bounds(region)), "打印范围不能截断动态区域");
            }
            field = "repeat";
        int start = area == null ? 0 : area.getStartRow();
            int end = area == null ? (print.getFixedFooter() == null ? sheet.getRowCount() - 1 : print.getFixedFooter().getEndRow()) : area.getEndRow();
            int headerEnd = start + print.getRepeatHeaderRows();
            require(headerEnd <= end + 1, "重复表头超出打印范围");
            for (Region region : sheet.getRegions()) {
                try {
                require(Set.of("NONE", "MINIMUM", "MULTIPLE").contains(Objects.toString(region.getPaddingMode(), "")), "补空行模式无效");
                if (!"NONE".equals(region.getPaddingMode())) {
                    require("DETAIL".equals(region.getType()) && "ROWS".equals(region.getDirection())
                            && sheet.getRegions().stream().noneMatch(child -> region.getId().equals(child.getParentId())), "补空行仅支持不含子区域的纵向明细");
                    require(region.getPaddingCount() >= 1 && region.getPaddingCount() <= MAX_DATA_ROWS, "补空行条数须为 1–10000");
                }
                require(!region.isPageBreakPerGroup() || "GROUP".equals(region.getType()) && "ROWS".equals(region.getDirection()), "每组另起页仅支持纵向分组区域");
            } catch (BusinessException ex) {
                throw new ReportValidationException(ex, "regions", sheet.getSysReportSheetId(), null, region == null ? null : region.getDatasetId(), "padding", region == null ? null : region.getId());
            }

                require(region.getEndRow() < start || region.getStartRow() >= headerEnd, "重复表头不能包含动态区域");
            }
            field = "fixed";
        Merge footer = print.getFixedFooter();
            if (footer != null) {
                range(footer, sheet);
                require(sheet.getCells().stream().noneMatch(c -> c.getRow() > footer.getEndRow()) && sheet.getLayers().stream().noneMatch(l -> l.getAnchorRow() > footer.getEndRow()), "固定表尾后不能存在可打印内容");
                require(footer.getEndRow() == end && footer.getStartRow() >= headerEnd
                        && footer.getStartColumn() == (area == null ? 0 : area.getStartColumn())
                        && footer.getEndColumn() == (area == null ? sheet.getColumnCount() - 1 : area.getEndColumn()), "表尾须为打印范围末尾连续整行，不能包含表头");
                for (Region region : sheet.getRegions()) require(!intersects(footer, bounds(region)), "固定表尾不能包含动态区域");
                for (Merge merge : sheet.getMerges()) require(!intersects(footer, merge) || encloses(footer, merge), "固定表尾不能截断合并单元格");
                if (area != null) require(encloses(area, footer), "打印范围须包含完整表尾");
            }
            field = "pagination";
        require(print.getPageBreakBeforeRows() != null && print.getPageBreakBeforeRows().size() <= sheet.getRowCount(), "手动分页点无效");
            for (Integer row : print.getPageBreakBeforeRows()) {
                require(row != null && row >= start && row <= end, "分页点超出打印范围");
                require(row == start || row >= headerEnd && (footer == null || row < footer.getStartRow()), "分页点不能位于表头或表尾内部");
                for (Merge merge : sheet.getMerges()) require(row <= merge.getStartRow() || row > merge.getEndRow(), "分页点不能截断合并单元格");
                for (Region region : sheet.getRegions()) require(row <= region.getStartRow() || row > region.getEndRow(), "动态区域内部请使用分组分页");
            }
            } catch (BusinessException ex) {
            if (ex instanceof ReportValidationException validation) throw validation;
                throw new ReportValidationException(ex, "print", sheet.getSysReportSheetId(), null, null, field, null);
            }
    }
    private static void range(Merge range, Sheet sheet) {
        require(range.getStartRow() >= 0 && range.getEndRow() >= range.getStartRow() && range.getEndRow() < sheet.getRowCount()
                && range.getStartColumn() >= 0 && range.getEndColumn() >= range.getStartColumn() && range.getEndColumn() < sheet.getColumnCount(), "打印选区超出工作表范围");
    }
    private static Merge bounds(Region region) {
        Merge range = new Merge(); range.setStartRow(region.getStartRow()); range.setEndRow(region.getEndRow());
        range.setStartColumn(region.getStartColumn()); range.setEndColumn(region.getEndColumn()); return range;
    }
    private static boolean intersects(Merge a, Merge b) {
        return a.getStartRow() <= b.getEndRow() && a.getEndRow() >= b.getStartRow()
                && a.getStartColumn() <= b.getEndColumn() && a.getEndColumn() >= b.getStartColumn();
    }
    private static boolean encloses(Merge a, Merge b) {
        return a.getStartRow() <= b.getStartRow() && a.getEndRow() >= b.getEndRow()
                && a.getStartColumn() <= b.getStartColumn() && a.getEndColumn() >= b.getEndColumn();
    }

    private static void requireField(Map<String, Set<String>> datasets, String datasetId, String fieldId) {
        var fields = datasets.get(datasetId);
        require(fields != null, "绑定的数据集不存在");
        require(fields.contains(fieldId), "绑定的字段不存在");
    }

    public static Field field(Map<String, Dataset> datasets, String datasetId, String fieldId) {
        Dataset dataset = datasets.get(datasetId);
        require(dataset != null, "绑定的数据集不存在");
        return dataset.getFields().stream().filter(f -> Objects.equals(f.getSysReportDatasetFieldId(), fieldId)).findFirst()
                .orElseThrow(() -> new ReportException("绑定的字段不存在"));
    }

    private void validateEditing(Sheet sheet) {
        require(sheet.getHiddenRows()!=null && sheet.getHiddenColumns()!=null && sheet.getRowHiddenExpressions()!=null,"隐藏配置不能为空");
        for(var entry:sheet.getHiddenRows().entrySet()) require(entry.getKey()>=0&&entry.getKey()<sheet.getRowCount()&&entry.getValue()!=null,"隐藏行索引无效");
        for(var entry:sheet.getHiddenColumns().entrySet()) require(entry.getKey()>=0&&entry.getKey()<sheet.getColumnCount()&&entry.getValue()!=null,"隐藏列索引无效");
        for(var entry:sheet.getRowHiddenExpressions().entrySet()) {
            require(entry.getKey()>=0&&entry.getKey()<sheet.getRowCount()&&entry.getValue()!=null,"行隐藏条件索引无效");
            if(entry.getValue().isBlank())continue;
            try {
                expressions.validate(entry.getValue());
                if(entry.getValue().matches("(?s).*\\brow[.\\[].*")) require(sheet.getRegions().stream().anyMatch(r->"DETAIL".equals(r.getType())&&"ROWS".equals(r.getDirection())&&entry.getKey()>=r.getStartRow()&&entry.getKey()<=r.getEndRow()),"行条件使用当前记录时须位于纵向明细区域");
            } catch (BusinessException ex) {
                var position = new Cell();
                position.setRow(entry.getKey());
                throw new ReportValidationException(ex, "cell", sheet.getSysReportSheetId(), position,
                        null, "rowHiddenExpression", null);
            }
        }
        for(Cell cell:sheet.getCells()) {
            String cellField = "hiddenExpression";
            try {
                String location=sheet.getSheetName()+"/"+(cell.getRow()+1)+","+(cell.getColumn()+1);
                if(cell.getHiddenExpression()!=null&&!cell.getHiddenExpression().isBlank())expressions.validate(cell.getHiddenExpression());
                cellField = "expression";
            if(cell.getExpression()!=null&&cell.getExpression().matches("(?s).*\\bROWNO\\s*\\(.*"))require(sheet.getRegions().stream().anyMatch(r->"ROWS".equals(r.getDirection())&&("DETAIL".equals(r.getType())||"GROUP".equals(r.getType()))&&cell.getRow()>=r.getStartRow()+r.getHeaderRows()&&cell.getRow()<=r.getEndRow()-r.getFooterRows()&&cell.getColumn()>=r.getStartColumn()&&cell.getColumn()<=r.getEndColumn()),location+"序号只能用于纵向明细区域");
                cellField = "diagonal";
            if(cell.getDiagonal()!=null){
                    require(cell.getDiagonal().getDirection()!=null&&Set.of("UP","DOWN").contains(cell.getDiagonal().getDirection()),"斜线方向无效");
                    require(cell.getBinding()==null&&(cell.getExpression()==null||cell.getExpression().isBlank()),"斜线表头须先清除绑定或表达式");
                    require(cell.getDiagonal().getFirst()!=null&&cell.getDiagonal().getSecond()!=null&&cell.getDiagonal().getFirst().length()<=1000&&cell.getDiagonal().getSecond().length()<=1000,"斜线标题最多 1000 字");
                }
                cellField = "merge";
            DynamicMerge merge=cell.getDynamicMerge();if(merge==null)continue;
                require(merge.getMode()!=null&&Set.of("REGION","EQUAL").contains(merge.getMode()),"动态合并模式无效");
                Region region=sheet.getRegions().stream().filter(r->r.getId().equals(merge.getRegionId())).findFirst().orElseThrow(()->new ReportException("动态合并所属区域不存在"));
                require("DETAIL".equals(region.getType())&&"ROWS".equals(region.getDirection())&&sheet.getRegions().stream().noneMatch(r->region.getId().equals(r.getParentId())),"动态合并仅支持叶子纵向明细");
                require(cell.getRow()==region.getStartRow(),location+"动态合并须从明细首行开始");
                boolean inside=cell.getColumn()>=region.getStartColumn()&&cell.getColumn()<=region.getEndColumn();
                require("EQUAL".equals(merge.getMode())==inside,"相邻值须位于明细内，固定标签须位于明细旁");
                require(sheet.getMerges().stream().noneMatch(m->m.getStartColumn()<=cell.getColumn()&&m.getEndColumn()>=cell.getColumn()&&m.getStartRow()<=region.getEndRow()&&m.getEndRow()>=region.getStartRow()),"动态合并不能覆盖静态合并");
                require(sheet.getCells().stream().noneMatch(c->c!=cell&&c.getColumn()==cell.getColumn()&&c.getRow()>=region.getStartRow()&&c.getRow()<=region.getEndRow()&&(c.getBinding()!=null||c.getExpression()!=null||!Objects.toString(c.getValue(),"").isEmpty()||c.getDynamicMerge()!=null)),"动态合并不能覆盖其他内容");
                require(sheet.getLayers().stream().noneMatch(l->l.getAnchorColumn()==cell.getColumn()&&l.getAnchorRow()>=region.getStartRow()&&l.getAnchorRow()<=region.getEndRow()),"动态合并不能覆盖图层");
                require(cell.getDiagonal()==null,"动态合并不能包含斜线表头");
            } catch (BusinessException ex) {
                throw new ReportValidationException(ex, "cell", sheet.getSysReportSheetId(), cell, null, cellField, cell.getId());
            }
        }
    }

    private static void style(Style style) {
        require(style != null, "单元格样式不能为空");
        require(ReportFonts.supported(style.getFontFamily()), "不支持的报表字体");
        dimension(style.getFontSize(), 5, 100, "字号");
        require(style.getColor() != null && style.getColor().matches("#[0-9a-fA-F]{6}")
                && style.getBackground() != null && style.getBackground().matches("#[0-9a-fA-F]{6}"), "样式颜色无效");
        require(style.getAlign() != null && Set.of("left", "center", "right").contains(style.getAlign())
                && style.getVerticalAlign() != null && Set.of("top", "middle", "bottom").contains(style.getVerticalAlign()), "单元格对齐方式无效");
        require(style.getFormat() == null || style.getFormat().length() <= 100, "单元格格式过长");
        if (style.getBorders() != null) {
            require(style.getBorders().size() <= 4, "单元格边框数量无效");
            style.getBorders().forEach((side, line) -> {
                require(side != null && Set.of("top", "right", "bottom", "left").contains(side), "边框方向无效");
                require(line != null && line.getStyle() != null && Set.of("thin", "medium", "thick", "dashed", "dotted", "double").contains(line.getStyle()), "边框线型无效");
                require(line.getColor() != null && line.getColor().matches("#[0-9a-fA-F]{6}"), "边框颜色无效");
            });
            style.setBorder(!style.getBorders().isEmpty());
        }
    }

    private static String parent(String value) { return value == null || value.isBlank() ? null : value; }
    private static void coordinate(Sheet sheet, int row, int column) {
        require(row >= 0 && row < sheet.getRowCount() && column >= 0 && column < sheet.getColumnCount(), "设计元素坐标越界");
    }
    private static void unique(Set<String> ids, String value, String label) {
        id(value, label);
        require(ids.add(value), label + "标识重复");
    }
    private static void id(String value, String label) { require(value != null && value.matches("[0-9a-f]{32}"), label + "标识无效"); }
    public void validateDataset(Dataset dataset) { validateDataset(dataset, new HashSet<>()); }

    public void validateDatasetChanges(ReportDefinition previous, ReportDefinition next) {
        for (var old : previous.getDatasets()) {
            var current = next.getDatasets().stream().filter(d -> d.getSysReportDatasetId().equals(old.getSysReportDatasetId())).findFirst().orElse(null);
            if (current == null || !current.getDatasetCode().equals(old.getDatasetCode()) || !current.getProviderCode().equals(old.getProviderCode())
                    || ReportApiDataset.matches(old) && !Objects.equals(ReportApiDataset.source(old), ReportApiDataset.source(current))
                    )
                require(!datasetUsed(next, old, null), "数据集仍被引用，不能删除、改码或更换来源：" + old.getDatasetName());
            if (current == null) continue;
            for (var field : old.getFields()) {
                var changed = current.getFields().stream().filter(f -> f.getSysReportDatasetFieldId().equals(field.getSysReportDatasetFieldId())).findFirst().orElse(null);
                if (changed == null || !changed.getFieldCode().equals(field.getFieldCode()) || !changed.getDataType().equals(field.getDataType()))
                    require(!datasetUsed(next, old, field), "字段仍被引用，不能移除或改变编码、来源、类型：" + field.getFieldName());
            }
            for (var param : old.getParams()) {
                boolean kept = current.getParams().stream().anyMatch(p -> p.getSysReportDatasetParamId().equals(param.getSysReportDatasetParamId()) && p.getParamCode().equals(param.getParamCode()));
                if (!kept) require(next.getSheets().stream().noneMatch(s -> s.getCells().stream().anyMatch(c -> parameterUsed(c.getExpression(), old, param) || parameterUsed(c.getHiddenExpression(),old,param)
                        || c.getConditions().stream().anyMatch(condition -> parameterUsed(condition.getExpression(), old, param)))
                        || s.getLayers().stream().anyMatch(l -> parameterUsed(l.getExpression(), old, param)) || s.getRowHiddenExpressions().values().stream().anyMatch(v->parameterUsed(v,old,param))), "参数仍被表达式引用：" + param.getParamName());
            }
        }
    }

    private static final Pattern LITERALS = Pattern.compile(
            "\\[\\s*(?:'(\\w+)'|\"(\\w+)\")\\s*\\]|'(?:\\\\.|[^'\\\\])*'|\"(?:\\\\.|[^\"\\\\])*\"");
    private static final Pattern ACCESS = Pattern.compile("\\b(data|params|row|group)\\.(\\w+)(?:\\.(\\w+))?");

    private static String expressionPath(String text) {
        return LITERALS.matcher(text).replaceAll(m -> {
            if (m.group(1) != null) return "." + m.group(1);
            if (m.group(2) != null) return "." + m.group(2);
            return " ";
        }).replaceAll("\\s*\\.\\s*", ".");
    }

    private static boolean parameterUsed(String expression, Dataset dataset, Param param) {
        if (expression == null || !expression.contains("params")) return false;
        var access = ACCESS.matcher(expressionPath(expression));
        while (access.find()) {
            if ("params".equals(access.group(1)) && dataset.getDatasetCode().equals(access.group(2))
                    && param.getParamCode().equals(access.group(3))) return true;
        }
        return false;
    }

    // 与运行时 area 的上下文一致，嵌套区域使用最内层数据集。区域外沿用原有引用保护。
    private static String contextDataset(Sheet sheet, int row, Integer column) {
        Region owner = null;
        for (Region region : sheet.getRegions()) {
            if (row < region.getStartRow() || row > region.getEndRow() ||
                    column != null && (column < region.getStartColumn() || column > region.getEndColumn())) continue;
            if (owner == null || region.getStartRow() >= owner.getStartRow() && region.getEndRow() <= owner.getEndRow()
                    && region.getStartColumn() >= owner.getStartColumn() && region.getEndColumn() <= owner.getEndColumn()) {
                owner = region;
            }
        }
        return owner == null ? null : owner.getDatasetId();
    }

    private static boolean expressionUses(String expression, Dataset dataset, Field field, String owner) {
        if (expression == null || expression.isBlank()) return false;
        var access = ACCESS.matcher(expressionPath(expression));
        while (access.find()) {
            String scope = access.group(1), name = access.group(2);
            if ("data".equals(scope) || "params".equals(scope)) {
                if (dataset.getDatasetCode().equals(name) && (field == null ||
                        "data".equals(scope) && field.getFieldCode().equals(access.group(3)))) return true;
            } else if ((owner == null || owner.equals(dataset.getSysReportDatasetId())) &&
                    (field == null ? dataset.getFields().stream().anyMatch(f -> name.equals(f.getFieldCode()))
                            : name.equals(field.getFieldCode()))) return true;
        }
        return false;
    }

    private static boolean datasetUsed(ReportDefinition definition, Dataset dataset, Field field) {
        String id = dataset.getSysReportDatasetId(), fieldId = field == null ? null : field.getSysReportDatasetFieldId();
        for (var sheet : definition.getSheets()) {
            for (var entry : sheet.getRowHiddenExpressions().entrySet()) {
                if (expressionUses(entry.getValue(), dataset, field, contextDataset(sheet, entry.getKey(), null))) return true;
            }
            for (var cell : sheet.getCells()) {
                var binding = cell.getBinding();
                if (binding != null && id.equals(binding.getDatasetId()) && (fieldId == null || fieldId.equals(binding.getFieldId()))) return true;
                if (cell.getExpression() == null && cell.getHiddenExpression() == null && cell.getConditions().isEmpty()) continue;
                String owner = contextDataset(sheet, cell.getRow(), cell.getColumn());
                if (expressionUses(cell.getExpression(), dataset, field, owner)
                        || expressionUses(cell.getHiddenExpression(), dataset, field, owner)
                        || cell.getConditions().stream().anyMatch(c -> expressionUses(c.getExpression(), dataset, field, owner))) return true;
            }
            for (var region : sheet.getRegions()) if (id.equals(region.getDatasetId()) && (fieldId == null || region.getGroupFieldIds().contains(fieldId)
                    || fieldId.equals(region.getRowFieldId()) || fieldId.equals(region.getColumnFieldId()) || fieldId.equals(region.getValueFieldId()))) return true;
            for (var layer : sheet.getLayers()) {
                if (id.equals(layer.getDatasetId()) && (fieldId == null || fieldId.equals(layer.getCategoryFieldId()) || fieldId.equals(layer.getValueFieldId()))
                        || expressionUses(layer.getExpression(), dataset, field, contextDataset(sheet, layer.getAnchorRow(), layer.getAnchorColumn()))) return true;
            }
        }
        return definition.getLinks().stream().anyMatch(link -> link.getConfig().containsValue(fieldId == null ? id : fieldId));
    }

    private void validateDataset(Dataset dataset, Set<String> ids) {
        require(dataset != null, "数据集配置不能为空");
        unique(ids, dataset.getSysReportDatasetId(), "数据集");
        code(dataset.getDatasetCode(), "数据集编码");
        text(dataset.getDatasetName(), 100, "数据集名称");
        require(dataset.getProviderCode() != null && dataset.getProviderCode().matches("[A-Za-z0-9_.-]{1,100}"), "数据提供器编码无效");
        if (ReportApiDataset.matches(dataset)) ReportApiDataset.validateConfig(dataset);
        require(!"designer.feign".equals(dataset.getProviderCode()), "模板依赖未接入的 Feign 数据源，请重新配置");
        require(dataset.getConfig() != null && (ReportJsonDataset.matches(dataset) ? Set.of("jsonText", "resultPath")
                : ReportApiDataset.matches(dataset) ? ReportApiDataset.CONFIG_KEYS
                : Set.of("parameterMappings", "resultPath")).containsAll(dataset.getConfig().keySet()), "数据集配置包含不支持的内容");
        require(dataset.getFields() != null && dataset.getFields().size() <= 200, "数据集字段数量无效");
        require(dataset.getParams() != null && dataset.getParams().size() <= 100, "数据集参数数量无效");
        Set<String> codes = new HashSet<>();
        for (Field field : dataset.getFields()) {
            try {
                require(field != null, "字段配置不能为空");
                unique(ids, field.getSysReportDatasetFieldId(), "字段");
                code(field.getFieldCode(), "字段编码");
                require(!Set.of("__proto__", "constructor", "prototype").contains(field.getFieldCode()), "字段编码无效");
                require(codes.add(field.getFieldCode()), "数据集字段编码重复");
                text(field.getFieldName(), 100, "字段名称");
                require(field.getDataType() != null && TYPES.contains(field.getDataType()), "字段数据类型无效");
                require(field.getFormat() != null, "字段格式无效");
            } catch (BusinessException ex) {
                throw new ReportValidationException(ex, "dataset", null, null, dataset.getSysReportDatasetId(), "fields", field == null ? null : field.getSysReportDatasetFieldId());
            }
        }
        codes.clear();
        Set<String> targets = new HashSet<>();
        for (Param param : dataset.getParams()) {
            try {
                require(param != null, "参数配置不能为空");
                unique(ids, param.getSysReportDatasetParamId(), "参数");
                code(param.getParamCode(), "参数编码");
                require(codes.add(param.getParamCode()), "数据集参数编码重复");
                require(targets.add(parameterTarget(dataset, param)), "提供器参数映射重复：" + param.getParamCode());
                text(param.getParamName(), 100, "参数名称");
                require(param.getDataType() != null && PARAM_TYPES.contains(param.getDataType()), "参数数据类型无效");
                require(param.getControlType() != null && Set.of("Input", "InputNumber", "DatePicker", "Switch", "Select", "MultiSelect").contains(param.getControlType()), "参数控件类型无效");
                require(param.getControl() != null, "参数控件配置无效");
                ReportValues.typed(param.getDefaultValue(), param.getDataType());
            } catch (BusinessException ex) {
                throw new ReportValidationException(ex, "dataset", null, null, dataset.getSysReportDatasetId(), "params", param == null ? null : param.getSysReportDatasetParamId());
            }
        }
        if (dataset.getConfig().get("parameterMappings") instanceof Map<?, ?> mapping)
            require(codes.containsAll(mapping.keySet()), "参数映射包含未声明的参数");
        if (ReportJsonDataset.matches(dataset)) ReportJsonDataset.validate(dataset);

    }

    public static String parameterTarget(Dataset dataset, Param param) {
        Object mapping = dataset.getConfig().get("parameterMappings");
        require(mapping == null || mapping instanceof Map<?, ?>, "参数映射必须是对象");
        if (!(mapping instanceof Map<?, ?> map) || !map.containsKey(param.getParamCode())) return param.getParamCode();
        Object target = map.get(param.getParamCode());
        require(target instanceof String name && !name.isBlank(), "提供器参数名无效");
        return (String) target;
    }

    /** 编辑时检查来源约束，旧模板运行时由提供器继续核对实际入参。 */
    public static void validateDeclaration(Dataset dataset, List<Field> fields,
                                           List<Param> params, boolean editing) {
        Map<String, String> fieldTypes = new HashMap<>();
        fields.forEach(field -> fieldTypes.put(field.getFieldCode(), field.getDataType()));
        for (var field : dataset.getFields()) {
            if (!Objects.equals(field.getDataType(), fieldTypes.get(field.getFieldCode()))) {
                throw new ReportValidationException(new ReportException("字段不在来源声明范围内或类型已变化：" + field.getFieldCode()),
                        "dataset", null, null, dataset.getSysReportDatasetId(), "fields", field.getSysReportDatasetFieldId());
            }
        }
        Map<String, Param> remaining = new HashMap<>();
        params.forEach(p -> remaining.put(p.getParamCode(), p));
        for (var param : dataset.getParams()) {
            try {
                String target = parameterTarget(dataset, param);
                var declared = remaining.remove(target);
                require(declared != null, "参数映射重复或目标不存在：" + target);
                require(declared.getDataType().equals(param.getDataType()), "参数类型与来源不一致：" + target);
                require(!editing || !declared.isRequired() || param.isRequired(), "业务必填参数不能取消必填：" + target);
            } catch (BusinessException ex) {
                throw new ReportValidationException(ex, "dataset", null, null, dataset.getSysReportDatasetId(), "params", param.getSysReportDatasetParamId());
            }
        }
        for (var param : remaining.values()) {
            if (!param.isRequired()) continue;
            try {
                ReportValues.required(ReportValues.typed(param.getDefaultValue(), param.getDataType()), true, param.getParamName());
            } catch (BusinessException ex) {
                throw new ReportValidationException(new ReportException("缺少业务必填参数映射：" + param.getParamCode(), ex),
                        "dataset", null, null, dataset.getSysReportDatasetId(), "params", null);
            }
        }
    }

    private static void code(String value, String label) { require(value != null && value.matches("[A-Za-z_][A-Za-z0-9_]{0,49}"), label + "只能包含字母、数字和下划线"); }
    private static void text(String value, int length, String label) { require(value != null && !value.isBlank() && value.length() <= length, label + "不能为空或超过 " + length + " 字"); }
    private static void dimension(double value, double min, double max, String label) { require(Double.isFinite(value) && value >= min && value <= max, label + "超出允许范围"); }
    public static void require(boolean condition, String message) { if (!condition) throw new ReportException(message); }
}
