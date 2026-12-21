package com.joeableframework.admin.modules.designer.engine;

import tools.jackson.databind.ObjectMapper;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;
import com.googlecode.aviator.Expression;
import com.joeableframework.admin.modules.designer.application.ReportJson;
import com.joeableframework.admin.modules.designer.domain.dto.record.ExpandedReport;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPagination;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPagination.Span;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.*;
import com.joeableframework.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.*;
import java.util.regex.Pattern;
import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

@Component
@RequiredArgsConstructor
public class ReportEngine {
    private static final Pattern CELL_REFERENCE = Pattern.compile("cells\\[['\"]([a-f0-9]{32})['\"]\\]");
    private final ObjectMapper json = ReportJson.createMapper();
    private final ReportExpressions expressions;
    private final ReportDefinitionValidator validator;

    public ExpandedReport expand(String runId, ReportDefinition definition,
                                 Map<String, List<Map<String, Object>>> data,
                                 Map<String, Map<String, Object>> parameters) {
        return expandValidated(runId, validator.validateForRun(definition, false), data, parameters);
    }

    public ExpandedReport expandValidated(String runId, ReportDefinitionValidator.Validated input,
                                           Map<String, List<Map<String, Object>>> data,
                                           Map<String, Map<String, Object>> parameters) {
        ReportDefinition definition = input.definition();
        Run run = new Run(definition, data, parameters, expressions);
        List<Sheet> sheets = new ArrayList<>();
        Map<String, ReportPagination> pagination = new LinkedHashMap<>();
        for (Sheet source : definition.getSheets()) {
            Block block = area(run, source, 0, source.getRowCount() - 1, 0, source.getColumnCount() - 1,
                    null, new Context(null, Map.of(), List.of(), "root"));
            visible(source, block);
            mergeEqual(run,block);
            block.cells.removeIf(c -> block.dynamicMerges.stream().anyMatch(m -> !m.elementId().equals(c.getId()) && c.getRow()>=m.startRow()&&c.getRow()<=m.endRow()&&c.getColumn()>=m.startColumn()&&c.getColumn()<=m.endColumn()));
            Sheet sheet = json.convertValue(source, Sheet.class);
            sheet.setHiddenRows(Map.of()); sheet.setHiddenColumns(Map.of()); sheet.setRowHiddenExpressions(Map.of());
            sheet.setCells(block.cells);
            sheet.setMerges(block.merges);
            sheet.setLayers(block.layers);
            sheet.setRegions(List.of());
            sheet.setRowCount(Math.max(1, block.heights.size()));
            sheet.setColumnCount(Math.max(1, block.widths.size()));
            sheet.setRowHeights(indexed(block.heights));
            sheet.setColumnWidths(indexed(block.widths));
            pagination.put(sheet.getSysReportSheetId(), ReportPaginationBuilder.build(source, sheet, block));
            sheets.add(sheet);
        }
        return new ExpandedReport(runId, definition.getSysReportId(), definition.getVersion(), definition.getReportName(), sheets, pagination);
    }

    private static void mergeEqual(Run run,Block block) {
        Map<String,List<Cell>> groups=new LinkedHashMap<>();
        for(Cell cell:block.cells)if(cell.getDynamicMerge()!=null&&"EQUAL".equals(cell.getDynamicMerge().getMode())&&!cell.getId().startsWith("padding:")) {
            String key=cell.getId().substring(0,cell.getId().lastIndexOf('/'));
            groups.computeIfAbsent(key,k->new ArrayList<>()).add(cell);
        }
        for(List<Cell> values:groups.values()) {
            values.sort(Comparator.comparingInt(Cell::getRow));
            for(int index=0;index<values.size();) {
                Cell first=values.get(index);Object raw=run.renderValues.get(first.getId());int end=index+1,last=recordEnd(block,first);
                if(raw!=null&&!raw.toString().isEmpty())while(end<values.size()&&values.get(end).getRow()==last+1&&equalValues(raw,run.renderValues.get(values.get(end).getId())))last=recordEnd(block,values.get(end++));
                block.dynamicMerges.add(new ReportPagination.DynamicSpan(first.getRow(),last,first.getColumn(),first.getColumn(),first.getId()));index=end;
            }
        }
    }
    private static int recordEnd(Block block,Cell cell){return block.blocks.stream().filter(b->cell.getRow()>=b.startRow()&&cell.getRow()<=b.endRow()&&cell.getColumn()>=b.startColumn()&&cell.getColumn()<=b.endColumn()).mapToInt(Span::endRow).min().orElse(cell.getRow());}

    private static void visible(Sheet source, Block block) {
        Set<Integer> hiddenCols = new HashSet<>();
        for (int c=0;c<block.columnOrigins.size();c++) if (Boolean.TRUE.equals(source.getHiddenColumns().get(block.columnOrigins.get(c)))) hiddenCols.add(c);
        if (block.hiddenRows.isEmpty() && hiddenCols.isEmpty()) return;
        String location = "工作表「"+source.getSheetName()+"」";
        for(int row:block.hiddenRows) {
            int original=block.rowOrigins.get(row); int start="MANUAL".equals(source.getPrint().getRangeMode())&&source.getPrint().getRange()!=null?source.getPrint().getRange().getStartRow():0;
            require(original<start || original>=start+source.getPrint().getRepeatHeaderRows(),location+"不能隐藏重复表头行");
            Merge footer=source.getPrint().getFixedFooter();
            require(footer==null || original<footer.getStartRow() || original>footer.getEndRow(),location+"不能隐藏固定表尾行");
        }
        for(Merge merge:block.merges) {
            checkHidden(block.hiddenRows,merge.getStartRow(),merge.getEndRow(),location+"隐藏行不能截断合并单元格");
            checkHidden(hiddenCols,merge.getStartColumn(),merge.getEndColumn(),location+"隐藏列不能截断合并单元格");
        }
        for(Layer layer:block.layers) {
            checkHidden(block.hiddenRows,layer.getAnchorRow(),ReportPaginationBuilder.edge(block.heights,layer.getAnchorRow(),layer.getOffsetY()+layer.getHeight()),location+"隐藏行不能截断图层");
            checkHidden(hiddenCols,layer.getAnchorColumn(),ReportPaginationBuilder.edge(block.widths,layer.getAnchorColumn(),layer.getOffsetX()+layer.getWidth()),location+"隐藏列不能截断图层");
        }
        int[] rows=visibleIndex(block.heights.size(),block.hiddenRows), cols=visibleIndex(block.widths.size(),hiddenCols);
        Map<String,Cell> primary=new HashMap<>();block.cells.forEach(c->primary.put(c.getId(),c));
        block.cells.removeIf(c->rows[c.getRow()]<0 || cols[c.getColumn()]<0);
        for(Cell cell:block.cells){cell.setRow(rows[cell.getRow()]);cell.setColumn(cols[cell.getColumn()]);}
        block.merges.removeIf(m->rows[m.getStartRow()]<0 || cols[m.getStartColumn()]<0);
        for(Merge m:block.merges){m.setStartRow(rows[m.getStartRow()]);m.setEndRow(rows[m.getEndRow()]);m.setStartColumn(cols[m.getStartColumn()]);m.setEndColumn(cols[m.getEndColumn()]);}
        block.layers.removeIf(l->rows[l.getAnchorRow()]<0 || cols[l.getAnchorColumn()]<0);
        for(Layer l:block.layers){l.setAnchorRow(rows[l.getAnchorRow()]);l.setAnchorColumn(cols[l.getAnchorColumn()]);}
        List<Span> spans=new ArrayList<>();
        for(Span b:block.blocks){int r0=kept(rows,b.startRow(),b.endRow(),false),r1=kept(rows,b.startRow(),b.endRow(),true),c0=kept(cols,b.startColumn(),b.endColumn(),false),c1=kept(cols,b.startColumn(),b.endColumn(),true);if(r0>=0&&c0>=0)spans.add(new Span(r0,r1,c0,c1));}
        block.blocks.clear();block.blocks.addAll(spans);
        List<ReportPagination.DynamicSpan> dynamic=new ArrayList<>();
        for(var m:block.dynamicMerges){int r0=kept(rows,m.startRow(),m.endRow(),false),r1=kept(rows,m.startRow(),m.endRow(),true),c0=kept(cols,m.startColumn(),m.endColumn(),false),c1=kept(cols,m.startColumn(),m.endColumn(),true);
            Cell label=primary.get(m.elementId());
            if(r0>=0&&c0>=0&&label!=null){if(!block.cells.contains(label))block.cells.add(label);label.setRow(r0);label.setColumn(c0);dynamic.add(new ReportPagination.DynamicSpan(r0,r1,c0,c1,m.elementId()));}}
        block.dynamicMerges.clear();block.dynamicMerges.addAll(dynamic);
        block.breaks.replaceAll(r->kept(rows,r,rows.length-1,false));block.breaks.removeIf(r->r<0);
        retain(block.heights,block.hiddenRows);retain(block.rowOrigins,block.hiddenRows);retain(block.widths,hiddenCols);retain(block.columnOrigins,hiddenCols);
    }
    private static void checkHidden(Set<Integer> hidden,int start,int end,String message){long count=hidden.stream().filter(i->i>=start&&i<=end).count();require(count==0||count==end-start+1,message);}
    private static int[] visibleIndex(int size,Set<Integer> hidden){int[] result=new int[size];int index=0;for(int i=0;i<size;i++)result[i]=hidden.contains(i)?-1:index++;return result;}
    private static int kept(int[] map,int start,int end,boolean last){int result=-1;for(int i=start;i<=end;i++)if(map[i]>=0){result=map[i];if(!last)break;}return result;}
    private static <T> void retain(List<T> values,Set<Integer> removed){for(int i=values.size()-1;i>=0;i--)if(removed.contains(i))values.remove(i);}

    private record AreaKey(String sheetId, String parentId, int r0, int r1, int c0, int c1) {}

    private Block area(Run run, Sheet sheet, int r0, int r1, int c0, int c1, String parentId, Context context) {
        run.checkBudget();
        Block result = new Block();
        for (int row = r0; row <= r1; row++) { result.heights.add(sheet.getRowHeights().getOrDefault(row, 7.0)); result.rowOrigins.add(row); }
        for (int column = c0; column <= c1; column++) { result.widths.add(sheet.getColumnWidths().getOrDefault(column, 22.0)); result.columnOrigins.add(column); }
        List<Region> children = sheet.getRegions().stream().filter(r -> Objects.equals(blank(r.getParentId()), parentId)
                && r.getStartRow() >= r0 && r.getEndRow() <= r1 && r.getStartColumn() >= c0 && r.getEndColumn() <= c1).toList();
        for (int row = r0; row <= r1; row++) {
            int current=row;
            if(children.stream().anyMatch(child->current>=child.getStartRow()&&current<=child.getEndRow()))continue;
            String expression = sheet.getRowHiddenExpressions().get(row);
            if(expression!=null&&!expression.isBlank()&&!context.padding)resolveReferences(run,sheet,expression,context,new HashSet<>());
            if (Boolean.TRUE.equals(sheet.getHiddenRows().get(row)) || !context.padding && expression != null && !expression.isBlank()
                    && Boolean.TRUE.equals(run.evaluate(expression, environment(run, context), sheet.getSheetName() + "/行" + (row+1)))) result.hiddenRows.add(row-r0);
        }

        // 同一明细区域可能重复展开数千次，只筛选一次模板格，仍按模板原顺序计算。
        var key = new AreaKey(sheet.getSysReportSheetId(), parentId, r0, r1, c0, c1);
        List<Cell> originals = run.templates.computeIfAbsent(key, ignored -> sheet.getCells().stream()
                .filter(cell -> inside(cell.getRow(), cell.getColumn(), r0, r1, c0, c1))
                .filter(cell -> children.stream().noneMatch(region -> inside(cell.getRow(), cell.getColumn(), region)))
                .toList());
        for (Cell original : originals) {
            Cell cell = json.convertValue(original, Cell.class);
            Object value = context.padding && (original.getBinding() != null || original.getExpression() != null)
                    ? "" : value(run, sheet, original, context, new HashSet<>());
            boolean hidden = original.isHidden();
            if (!context.padding && original.getHiddenExpression() != null && !original.getHiddenExpression().isBlank()) {
                resolveReferences(run, sheet, original.getHiddenExpression(), context, new HashSet<>());
                Map<String, Object> hiding = environment(run, context); hiding.put("value", value);
                hidden |= Boolean.TRUE.equals(run.evaluate(original.getHiddenExpression(), hiding, sheet.getSheetName()+"/"+original.getId()));
            }
            cell.setRawValue(value);
            cell.setValue(hidden ? "" : original.getDiagonal()!=null ? original.getDiagonal().getFirst()+"\n"+original.getDiagonal().getSecond() : format(value, effectiveFormat(run, original)));
            if (hidden) cell.setDiagonal(null);
            cell.setHidden(false); cell.setHiddenExpression(null);
            cell.setId((context.padding ? "padding:" : "") + original.getId() + ":" + context.path);
            run.renderValues.put(cell.getId(), value);
            cell.setRow(original.getRow() - r0);
            cell.setColumn(original.getColumn() - c0);
            Map<String, Object> env = original.getConditions().isEmpty() ? new HashMap<>() : environment(run, context);
            env.put("value", value);
            env.put("cells", context.values);
            for (Condition condition : context.padding ? List.<Condition>of() : original.getConditions()) {
                resolveReferences(run, sheet, condition.getExpression(), context, new HashSet<>());
                if (Boolean.TRUE.equals(run.evaluate(condition.getExpression(), env, sheet.getSheetName() + "/" + original.getId()))) {
                    cell.setStyle(json.convertValue(condition.getStyle(), Style.class));
                }
            }
            cell.setBinding(null);
            cell.setExpression(null);
            cell.setConditions(List.of());
            result.cells.add(cell);
            run.consumeCell();
        }
        for (Merge original : sheet.getMerges()) {
            if (!inside(original.getStartRow(), original.getStartColumn(), r0, r1, c0, c1)
                    || !inside(original.getEndRow(), original.getEndColumn(), r0, r1, c0, c1)) continue;
            if (children.stream().anyMatch(r -> inside(original.getStartRow(), original.getStartColumn(), r))) continue;
            Merge merge = json.convertValue(original, Merge.class);
            move(merge, -r0, -c0);
            result.merges.add(merge);
        }
        for (Layer original : sheet.getLayers()) {
            if (!inside(original.getAnchorRow(), original.getAnchorColumn(), r0, r1, c0, c1)
                    || children.stream().anyMatch(r -> inside(original.getAnchorRow(), original.getAnchorColumn(), r))) continue;
            if (context.padding && (original.getExpression() != null || "CHART".equals(original.getType()) || "BARCODE".equals(original.getType()))) continue;
            Layer layer = json.convertValue(original, Layer.class);
            layer.setId((context.padding ? "padding:" : "") + original.getId() + ":" + context.path);
            layer.setAnchorRow(original.getAnchorRow() - r0);
            layer.setAnchorColumn(original.getAnchorColumn() - c0);
            if (original.getExpression() != null && !original.getExpression().isBlank()) {
                layer.setText(Objects.toString(run.evaluate(original.getExpression(), environment(run, context),
                        sheet.getSheetName() + "/图层"), ""));
            }
            layer.setExpression(null);
            if ("BARCODE".equals(layer.getType())) layer.setImage(barcode(layer.getText(), layer.getBarcodeFormat()));
            if ("CHART".equals(layer.getType())) {
                String category = run.field(layer.getDatasetId(), layer.getCategoryFieldId()).getFieldCode();
                String amount = run.field(layer.getDatasetId(), layer.getValueFieldId()).getFieldCode();
                layer.setChartData(run.data.get(layer.getDatasetId()).stream().map(row -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("name", Objects.toString(row.get(category), ""));
                    item.put("value", ReportExpressions.decimal(row.get(amount)));
                    return item;
                }).toList());
            }
            result.layers.add(layer);
        }
        boolean horizontal = !children.isEmpty() && "COLUMNS".equals(children.get(0).getDirection());
        List<Region> ordered = new ArrayList<>(children);
        ordered.sort(horizontal ? Comparator.comparingInt(Region::getStartColumn).reversed()
                : Comparator.comparingInt(Region::getStartRow).reversed());
        for (Region region : ordered) {
            Block expanded = region(run, sheet, region, context);
            result.replace(region.getStartRow() - r0, region.getEndRow() - r0,
                    region.getStartColumn() - c0, region.getEndColumn() - c0, expanded, horizontal, "CROSSTAB".equals(region.getType()));
            if(expanded.heights.isEmpty())result.cells.removeIf(label->label.getDynamicMerge()!=null&&"REGION".equals(label.getDynamicMerge().getMode())&&region.getId().equals(label.getDynamicMerge().getRegionId()));
            for (Cell label : result.cells) if (label.getDynamicMerge() != null && "REGION".equals(label.getDynamicMerge().getMode())
                    && region.getId().equals(label.getDynamicMerge().getRegionId()) && !expanded.heights.isEmpty()) {
                result.dynamicMerges.add(new ReportPagination.DynamicSpan(region.getStartRow()-r0, region.getStartRow()-r0+expanded.heights.size()-1,
                    label.getColumn(), label.getColumn(), label.getId()));
            }
        }
        return result;
    }

    private Block region(Run run, Sheet sheet, Region region, Context parent) {
        run.checkBudget();
        List<Map<String, Object>> records = run.data.get(region.getDatasetId());
        if (region.getRelationId() != null && !region.getRelationId().isBlank()) {
            Link relation = run.definition.getLinks().stream().filter(l -> l.getSysReportLinkId().equals(region.getRelationId())).findFirst().orElseThrow();
            String sourceField = run.field(parent.datasetId, Objects.toString(relation.getConfig().get("sourceFieldId"))).getFieldCode();
            String targetField = run.field(region.getDatasetId(), Objects.toString(relation.getConfig().get("targetFieldId"))).getFieldCode();
            Object key = parent.row.get(sourceField);
            records = records.stream().filter(row -> equalValues(row.get(targetField), key)).toList();
        }
        if ("CROSSTAB".equals(region.getType())) return cross(run, sheet, region, records, parent.path);
        Block result = new Block();
        if ("GROUP".equals(region.getType())) {
            Map<List<Object>, List<Map<String, Object>>> groups = new LinkedHashMap<>();
            for (Map<String, Object> row : records) {
                List<Object> key = region.getGroupFieldIds().stream().map(id -> row.get(run.field(region.getDatasetId(), id).getFieldCode())).toList();
                groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(row);
            }
            int groupIndex = 0;
            for (List<Map<String, Object>> group : groups.values()) {
                int groupStart = result.heights.size();
                if (region.isPageBreakPerGroup()) result.breaks.add(groupStart);
                String groupPath = parent.path + "/" + region.getId() + "/g" + groupIndex++;
                if (region.getHeaderRows() > 0) result.append(area(run, sheet, region.getStartRow(),
                        region.getStartRow() + region.getHeaderRows() - 1, region.getStartColumn(), region.getEndColumn(), region.getId(),
                        new Context(region.getDatasetId(), group.get(0), group, groupPath + "/head")), false);
                int lastStart = result.heights.size();
                for (int i = 0; i < group.size(); i++) {
                    lastStart = result.heights.size();
                    Block detail = area(run, sheet,
                        region.getStartRow() + region.getHeaderRows(), region.getEndRow() - region.getFooterRows(),
                        region.getStartColumn(), region.getEndColumn(), region.getId(),
                        new Context(region.getDatasetId(), group.get(i), group, groupPath + "/" + i).number(i+1));
                    detail.blocks.add(new Span(0, detail.heights.size() - 1, 0, detail.widths.size() - 1));
                    result.append(detail, false);
                    if (i == 0) result.blocks.add(new Span(groupStart, result.heights.size() - 1, 0, result.widths.size() - 1));
                }
                if (region.getFooterRows() > 0) result.append(area(run, sheet, region.getEndRow() - region.getFooterRows() + 1,
                        region.getEndRow(), region.getStartColumn(), region.getEndColumn(), region.getId(),
                        new Context(region.getDatasetId(), group.get(group.size() - 1), group, groupPath + "/foot")), false);
                result.blocks.add(new Span(lastStart, result.heights.size() - 1, 0, result.widths.size() - 1));
            }
        } else {
            int count = records.size();
            if (!"NONE".equals(region.getPaddingMode())) count = "MINIMUM".equals(region.getPaddingMode())
                    ? Math.max(count, region.getPaddingCount())
                    : Math.max(1, (count + region.getPaddingCount() - 1) / region.getPaddingCount()) * region.getPaddingCount();
            for (int i = 0; i < count; i++) {
                Context context = new Context(region.getDatasetId(), i < records.size() ? records.get(i) : Map.of(), records,
                        parent.path + "/" + region.getId() + "/" + i);
                if ("ROWS".equals(region.getDirection())) context.recordNumber = i + 1;
                context.padding = i >= records.size();
                Block detail = area(run, sheet, region.getStartRow(), region.getEndRow(),
                    region.getStartColumn(), region.getEndColumn(), region.getId(),
                    context);
                if ("ROWS".equals(region.getDirection())) detail.blocks.add(new Span(0, detail.heights.size() - 1, 0, detail.widths.size() - 1));
                result.append(detail, "COLUMNS".equals(region.getDirection()));
            }
        }
        if ("COLUMNS".equals(region.getDirection())) {
            if (result.heights.isEmpty()) for (int row = region.getStartRow(); row <= region.getEndRow(); row++) { result.heights.add(sheet.getRowHeights().getOrDefault(row, 7.0)); result.rowOrigins.add(row); }
        } else if (result.widths.isEmpty()) for (int col = region.getStartColumn(); col <= region.getEndColumn(); col++) { result.widths.add(sheet.getColumnWidths().getOrDefault(col, 22.0)); result.columnOrigins.add(col); }
        return result;
    }

    private Block cross(Run run, Sheet sheet, Region region, List<Map<String, Object>> rows, String path) {
        String rowKey = run.field(region.getDatasetId(), region.getRowFieldId()).getFieldCode();
        String colKey = run.field(region.getDatasetId(), region.getColumnFieldId()).getFieldCode();
        String valueKey = run.field(region.getDatasetId(), region.getValueFieldId()).getFieldCode();
        List<String> rowKeys = rows.stream().map(r -> Objects.toString(r.get(rowKey), "")).distinct().toList();
        List<String> colKeys = rows.stream().map(r -> Objects.toString(r.get(colKey), "")).distinct().toList();
        require((long) (rowKeys.size() + 2) * (colKeys.size() + 2) <= ReportDefinitionValidator.MAX_EXPANDED_CELLS, "交叉表规模超过安全上限");
        Map<CrossKey, Aggregate> totals = new HashMap<>();
        for (Map<String, Object> row : rows) {
            run.checkBudget();
            String r = Objects.toString(row.get(rowKey), ""), c = Objects.toString(row.get(colKey), "");
            for (CrossKey key : List.of(new CrossKey(r, c), new CrossKey(r, null), new CrossKey(null, c), new CrossKey(null, null))) {
                totals.computeIfAbsent(key, ignored -> new Aggregate()).add(row.get(valueKey), "COUNT".equals(region.getAggregate()));
            }
        }
        Block result = new Block();
        for (int row = 0; row < rowKeys.size() + 2; row++) { result.heights.add(7.0); result.rowOrigins.add(region.getStartRow() + Math.min(row, region.getEndRow() - region.getStartRow())); }
        for (int column = 0; column < colKeys.size() + 2; column++) { result.widths.add(25.0); result.columnOrigins.add(region.getStartColumn() + Math.min(column, region.getEndColumn() - region.getStartColumn())); }
        Style style = sheet.getCells().stream().filter(c -> inside(c.getRow(), c.getColumn(), region)).findFirst().map(Cell::getStyle).orElse(new Style());
        for (int r = 0; r < result.heights.size(); r++) {
            for (int c = 0; c < result.widths.size(); c++) {
                Object value;
                if (r == 0) value = c == 0 ? "" : c == colKeys.size() + 1 ? "合计" : colKeys.get(c - 1);
                else if (c == 0) value = r == rowKeys.size() + 1 ? "合计" : rowKeys.get(r - 1);
                else {
                    String selectedRow = r == rowKeys.size() + 1 ? null : rowKeys.get(r - 1);
                    String selectedColumn = c == colKeys.size() + 1 ? null : colKeys.get(c - 1);
                    value = totals.getOrDefault(new CrossKey(selectedRow, selectedColumn), new Aggregate()).value(region.getAggregate());
                }
                Cell cell = new Cell();
                cell.setId(region.getId() + ":" + path + ":" + r + ":" + c);
                cell.setRow(r);
                cell.setColumn(c);
                cell.setRawValue(value);
                cell.setValue(format(value, style.getFormat()));
                cell.setStyle(json.convertValue(style, Style.class));
                result.cells.add(cell);
                run.consumeCell();
            }
        }
        return result;
    }

    private Object value(Run run, Sheet sheet, Cell cell, Context context, Set<String> visiting) {
        if (context.values.containsKey(cell.getId())) return context.values.get(cell.getId());
        require(visiting.size() < 256, "单元格表达式依赖超过 256 层");
        require(visiting.add(cell.getId()), "单元格表达式存在循环引用：" + cell.getId());
        Object result = cell.getValue();
        if (cell.getBinding() != null) {
            Binding binding = cell.getBinding();
            List<Map<String, Object>> records = run.data.get(binding.getDatasetId());
            Map<String, Object> row = Objects.equals(context.datasetId, binding.getDatasetId()) ? context.row
                    : records.isEmpty() ? Map.of() : records.get(0);
            result = row.get(run.field(binding.getDatasetId(), binding.getFieldId()).getFieldCode());
        }
        if (cell.getExpression() != null && !cell.getExpression().isBlank()) {
            resolveReferences(run, sheet, cell.getExpression(), context, visiting);
            Map<String, Object> env = environment(run, context);
            env.put("cells", context.values);
            result = run.evaluate(cell.getExpression(), env, sheet.getSheetName() + "/" + cell.getId());
        }
        visiting.remove(cell.getId());
        context.values.put(cell.getId(), result);
        return result;
    }

    private void resolveReferences(Run run, Sheet sheet, String expression, Context context, Set<String> visiting) {
        var matcher = CELL_REFERENCE.matcher(expression);
        while (matcher.find()) {
            String reference = matcher.group(1);
            Cell source = run.cellIndex.get(sheet).get(reference);
            if (source == null) throw new ReportException("表达式引用了不存在的单元格");
            value(run, sheet, source, context, visiting);
        }
    }

    private Map<String, Object> environment(Run run, Context context) {
        Map<String, Object> env = new HashMap<>();
        env.put("row", context.row);
        env.put("params", run.parameters);
        env.put("data", run.columns);
        env.put("group", run.groupColumns.computeIfAbsent(context.group, ReportEngine::columns));
        env.put("cells", context.values);
        env.put("recordNumber", context.recordNumber);
        return env;
    }

    private String effectiveFormat(Run run, Cell cell) {
        if (cell.getStyle().getFormat() != null && !cell.getStyle().getFormat().isBlank()) return cell.getStyle().getFormat();
        if (cell.getBinding() == null) return null;
        Field field = run.field(cell.getBinding().getDatasetId(), cell.getBinding().getFieldId());
        return Objects.toString(field.getFormat().get("pattern"), null);
    }

    public static String format(Object value, String pattern) {
        return ReportFormatter.format(value, pattern);
    }

    private static Map<String, Object> columns(List<Map<String, Object>> rows) {
        Map<String, Object> values = new LinkedHashMap<>();
        Set<String> keys = new LinkedHashSet<>();
        rows.forEach(row -> keys.addAll(row.keySet()));
        for (String key : keys) values.put(key, rows.stream().map(row -> row.get(key)).toList());
        return values;
    }

    private static String barcode(String text, String format) {
        require(text != null && !text.isBlank() && text.length() <= 2000, "条码内容不能为空或过长");
        try {
            BitMatrix matrix = new MultiFormatWriter().encode(text, BarcodeFormat.valueOf(format), 400,
                    "QR_CODE".equals(format) ? 400 : 120, Map.of(EncodeHintType.CHARACTER_SET, "UTF-8", EncodeHintType.MARGIN, 4));
            BufferedImage image = new BufferedImage(matrix.getWidth(), matrix.getHeight(), BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < matrix.getHeight(); y++) for (int x = 0; x < matrix.getWidth(); x++) image.setRGB(x, y, matrix.get(x, y) ? 0 : 0xffffff);
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            ImageIO.write(image, "PNG", output);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (Exception ex) { throw new ReportException("条码内容或格式无效", ex); }
    }

    private static boolean equalValues(Object left, Object right) {
        if (left instanceof Number && right instanceof Number) return ReportExpressions.decimal(left).compareTo(ReportExpressions.decimal(right)) == 0;
        return Objects.equals(left, right);
    }
    private static boolean inside(int row, int column, Region region) { return inside(row, column, region.getStartRow(), region.getEndRow(), region.getStartColumn(), region.getEndColumn()); }
    private static boolean inside(int row, int column, int r0, int r1, int c0, int c1) { return row >= r0 && row <= r1 && column >= c0 && column <= c1; }
    private static String blank(String value) { return value == null || value.isBlank() ? null : value; }
    private static Map<Integer, Double> indexed(List<Double> values) {
        Map<Integer, Double> map = new LinkedHashMap<>();
        for (int i = 0; i < values.size(); i++) map.put(i, values.get(i));
        return map;
    }
    private static void move(Merge merge, int rows, int columns) {
        merge.setStartRow(merge.getStartRow() + rows); merge.setEndRow(merge.getEndRow() + rows);
        merge.setStartColumn(merge.getStartColumn() + columns); merge.setEndColumn(merge.getEndColumn() + columns);
    }

    private record CrossKey(String row, String column) {}
    private static final class Aggregate {
        int count; int numberCount; BigDecimal sum = BigDecimal.ZERO; BigDecimal min; BigDecimal max;
        void add(Object value, boolean countOnly) {
            count++;
            if (value == null || countOnly) return;
            BigDecimal number = ReportExpressions.decimal(value); numberCount++; sum = sum.add(number);
            min = min == null || number.compareTo(min) < 0 ? number : min;
            max = max == null || number.compareTo(max) > 0 ? number : max;
        }
        Object value(String function) {
            return switch (function) {
                case "COUNT" -> count;
                case "AVG" -> numberCount == 0 ? null : sum.divide(BigDecimal.valueOf(numberCount), MathContext.DECIMAL128);
                case "MIN" -> min;
                case "MAX" -> max;
                default -> sum;
            };
        }
    }
    private static final class Context {
        boolean padding;
        Integer recordNumber;
        final String datasetId;
        final Map<String, Object> row;
        final List<Map<String, Object>> group;
        final String path;
        final Map<String, Object> values = new HashMap<>();
        Context number(int value){recordNumber=value;return this;}
        Context(String datasetId, Map<String, Object> row, List<Map<String, Object>> group, String path) {
            this.datasetId = datasetId; this.row = row; this.group = group; this.path = path;
        }
    }
    private static final class Run {
        final ReportDefinition definition;
        final Map<String, List<Map<String, Object>>> data;
        final Map<String, Map<String, Object>> parameters = new LinkedHashMap<>();
        final Map<String, Object> columns = new LinkedHashMap<>();
        final Map<String, Object> renderValues = new HashMap<>();
        final Map<String, Expression> compiled = new HashMap<>();
        final Map<String, Map<String, Field>> fields = new HashMap<>();
        final Map<Sheet, Map<String, Cell>> cellIndex = new IdentityHashMap<>();
        final Map<AreaKey, List<Cell>> templates = new HashMap<>();
        final Map<List<Map<String, Object>>, Map<String, Object>> groupColumns = new IdentityHashMap<>();
        final ReportExpressions expressions;
        Object evaluate(String expression, Map<String, Object> env, String location) {
            return expressions.evaluate(compiled.computeIfAbsent(expression, expressions::validate), env, location);
        }
        int cellCount;
        final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        void checkBudget() { require(System.nanoTime() < deadline && !Thread.currentThread().isInterrupted(), "报表计算超过 10 秒限制或已被中断"); }
        void consumeCell() {
            require(++cellCount <= ReportDefinitionValidator.MAX_EXPANDED_CELLS, "展开后的单元格超过安全上限");
            if ((cellCount & 127) == 0) checkBudget();
        }
        Run(ReportDefinition definition, Map<String, List<Map<String, Object>>> data, Map<String, Map<String, Object>> parameters, ReportExpressions expressions) {
            this.expressions = expressions;
            this.definition = definition;
            this.data = data;
            for (Sheet sheet : definition.getSheets()) {
                Map<String, Cell> cells = new HashMap<>();
                sheet.getCells().forEach(cell -> cells.put(cell.getId(), cell));
                cellIndex.put(sheet, cells);
            }
            for (Dataset dataset : definition.getDatasets()) {
                require(data.containsKey(dataset.getSysReportDatasetId()), "运行缺少数据集：" + dataset.getDatasetName());
                this.parameters.put(dataset.getDatasetCode(), parameters.getOrDefault(dataset.getSysReportDatasetId(), Map.of()));
                Map<String, Object> values = columns(data.get(dataset.getSysReportDatasetId()));
                Map<String, Field> byId = new HashMap<>();
                for (Field field : dataset.getFields()) {
                    byId.put(field.getSysReportDatasetFieldId(), field);
                    values.putIfAbsent(field.getFieldCode(), List.of());
                }
                fields.put(dataset.getSysReportDatasetId(), byId);
                this.columns.put(dataset.getDatasetCode(), values);
            }
        }
        Field field(String datasetId, String fieldId) {
            var field = fields.getOrDefault(datasetId, Map.of()).get(fieldId);
            if (field == null) throw new ReportException("运行字段引用无效");
            return field;
        }
    }
    static final class Block {
        final List<Integer> rowOrigins = new ArrayList<>(), columnOrigins = new ArrayList<>(), breaks = new ArrayList<>();
        final List<Span> blocks = new ArrayList<>();
        final Set<Integer> hiddenRows = new HashSet<>();
        final List<ReportPagination.DynamicSpan> dynamicMerges = new ArrayList<>();
        final List<Double> heights = new ArrayList<>();
        final List<Double> widths = new ArrayList<>();
        final List<Cell> cells = new ArrayList<>();
        final List<Merge> merges = new ArrayList<>();
        final List<Layer> layers = new ArrayList<>();

        void append(Block next, boolean horizontal) {
            require((horizontal ? widths.size() + next.widths.size() : heights.size() + next.heights.size()) <= ReportDefinitionValidator.MAX_EXPANDED_CELLS,
                    "展开后的行列数量超过安全上限");
            int rowOffset = horizontal ? 0 : heights.size(), columnOffset = horizontal ? widths.size() : 0;
            add(next, rowOffset, columnOffset);
            if (horizontal) {
                widths.addAll(next.widths);
                columnOrigins.addAll(next.columnOrigins);
                if (heights.isEmpty()) { heights.addAll(next.heights); rowOrigins.addAll(next.rowOrigins); }
                else require(heights.size() == next.heights.size(), "横向区域展开后的高度不一致");
            } else {
                heights.addAll(next.heights);
                rowOrigins.addAll(next.rowOrigins);
                if (widths.isEmpty()) { widths.addAll(next.widths); columnOrigins.addAll(next.columnOrigins); }
                else require(widths.size() == next.widths.size(), "纵向区域展开后的宽度不一致");
            }
        }
        void add(Block next, int rows, int columns) {
            next.hiddenRows.forEach(r -> hiddenRows.add(r+rows));
            next.dynamicMerges.forEach(m -> dynamicMerges.add(new ReportPagination.DynamicSpan(m.startRow()+rows,m.endRow()+rows,m.startColumn()+columns,m.endColumn()+columns,m.elementId())));
            next.blocks.forEach(b -> blocks.add(new Span(b.startRow() + rows, b.endRow() + rows, b.startColumn() + columns, b.endColumn() + columns)));
            next.breaks.forEach(b -> breaks.add(b + rows));
            for (Cell cell : next.cells) { cell.setRow(cell.getRow() + rows); cell.setColumn(cell.getColumn() + columns); cells.add(cell); }
            for (Merge merge : next.merges) { move(merge, rows, columns); merges.add(merge); }
            for (Layer layer : next.layers) { layer.setAnchorRow(layer.getAnchorRow() + rows); layer.setAnchorColumn(layer.getAnchorColumn() + columns); layers.add(layer); }
        }
        void replace(int r0, int r1, int c0, int c1, Block next, boolean horizontal, boolean cross) {
            int rowDelta = next.heights.size() - (r1 - r0 + 1), colDelta = next.widths.size() - (c1 - c0 + 1);
            require(heights.size() + rowDelta <= ReportDefinitionValidator.MAX_EXPANDED_CELLS && widths.size() + colDelta <= ReportDefinitionValidator.MAX_EXPANDED_CELLS,
                    "展开后的行列数量超过安全上限");
            if (!horizontal || cross) {
                Set<Integer> moved = new HashSet<>(); hiddenRows.forEach(r -> moved.add(r>r1?r+rowDelta:r)); hiddenRows.clear(); hiddenRows.addAll(moved);
                dynamicMerges.replaceAll(m -> new ReportPagination.DynamicSpan(m.startRow()>r1?m.startRow()+rowDelta:m.startRow(),m.endRow()>r1?m.endRow()+rowDelta:m.endRow(),m.startColumn(),m.endColumn(),m.elementId()));
                blocks.replaceAll(b -> new Span(b.startRow() > r1 ? b.startRow() + rowDelta : b.startRow(), b.endRow() > r1 ? b.endRow() + rowDelta : b.endRow(), b.startColumn(), b.endColumn()));
                breaks.replaceAll(b -> b > r1 ? b + rowDelta : b);
                rowOrigins.subList(r0, r1 + 1).clear(); rowOrigins.addAll(r0, next.rowOrigins);
            }
            if (horizontal || cross) {
                blocks.replaceAll(b -> new Span(b.startRow(), b.endRow(), b.startColumn() > c1 ? b.startColumn() + colDelta : b.startColumn(), b.endColumn() > c1 ? b.endColumn() + colDelta : b.endColumn()));
                columnOrigins.subList(c0, c1 + 1).clear(); columnOrigins.addAll(c0, next.columnOrigins);
            }
            // shortcut: 同级区域共用展开轴，交叉轴布局须先拆成嵌套区域。
            if (horizontal && !cross) require(rowDelta == 0 || next.heights.isEmpty(), "横向区域不能改变高度");
            else if (!cross) require(colDelta == 0 || next.widths.isEmpty(), "纵向区域不能改变宽度");
            for (Cell cell : cells) {
                if ((!horizontal || cross) && cell.getRow() > r1) cell.setRow(cell.getRow() + rowDelta);
                if ((horizontal || cross) && cell.getColumn() > c1) cell.setColumn(cell.getColumn() + colDelta);
            }
            for (Merge merge : merges) {
                if ((!horizontal || cross) && merge.getStartRow() > r1) move(merge, rowDelta, 0);
                if ((horizontal || cross) && merge.getStartColumn() > c1) move(merge, 0, colDelta);
            }
            for (Layer layer : layers) {
                if ((!horizontal || cross) && layer.getAnchorRow() > r1) layer.setAnchorRow(layer.getAnchorRow() + rowDelta);
                if ((horizontal || cross) && layer.getAnchorColumn() > c1) layer.setAnchorColumn(layer.getAnchorColumn() + colDelta);
            }
            if (horizontal || cross) { widths.subList(c0, c1 + 1).clear(); widths.addAll(c0, next.widths); }
            if (!horizontal || cross) { heights.subList(r0, r1 + 1).clear(); heights.addAll(r0, next.heights); }
            add(next, r0, c0);
        }
    }
}
