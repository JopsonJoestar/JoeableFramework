package com.joeableframework.admin.modules.designer.engine;

import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPagination;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPagination.Span;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.*;
import java.util.*;
import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

final class ReportPaginationBuilder {
    private ReportPaginationBuilder() {}

    static ReportPagination build(Sheet source, Sheet sheet, ReportEngine.Block block) {
        PrintSettings print = source.getPrint();
        Set<String> bound = new HashSet<>();
        source.getCells().stream().filter(c -> c.getBinding() != null || c.getExpression() != null || c.isHidden() || c.getHiddenExpression()!=null&&!c.getHiddenExpression().isBlank() || c.getDiagonal()!=null).forEach(c -> bound.add(c.getId()));
        List<Cell> printable = sheet.getCells().stream().filter(cell -> {
            String[] parts = cell.getId().split(":");
            String id = "padding".equals(parts[0]) ? parts[1] : parts[0];
            Style style = cell.getStyle();
            return !Objects.toString(cell.getValue(), "").isEmpty() || bound.contains(id)
                    || (style.getBorders() == null ? style.isBorder() : !style.getBorders().isEmpty())
                    || style.getBackground() != null && !"#ffffff".equalsIgnoreCase(style.getBackground());
        }).toList();
        Merge range = null;
        if ("MANUAL".equals(print.getRangeMode())) {
            Merge selected = print.getRange();
            int r0 = first(block.rowOrigins, selected.getStartRow(), selected.getEndRow());
            int c0 = first(block.columnOrigins, selected.getStartColumn(), selected.getEndColumn());
            if (r0 >= 0 && c0 >= 0) range = range(r0, last(block.rowOrigins, selected.getStartRow(), selected.getEndRow()),
                    c0, last(block.columnOrigins, selected.getStartColumn(), selected.getEndColumn()));
        } else {
            int endRow = -1, endColumn = -1;
            for (Cell cell : printable) {
                endRow = Math.max(endRow, cell.getRow()); endColumn = Math.max(endColumn, cell.getColumn());
            }
            for (Merge merge : sheet.getMerges()) { endRow = Math.max(endRow, merge.getEndRow()); endColumn = Math.max(endColumn, merge.getEndColumn()); }
            for (Span span : block.blocks) { endRow = Math.max(endRow, span.endRow()); endColumn = Math.max(endColumn, span.endColumn()); }
            for (Layer layer : sheet.getLayers()) {
                endRow = Math.max(endRow, edge(block.heights, layer.getAnchorRow(), layer.getOffsetY() + layer.getHeight()));
                endColumn = Math.max(endColumn, edge(block.widths, layer.getAnchorColumn(), layer.getOffsetX() + layer.getWidth()));
            }
            if (print.getFixedFooter() != null) {
                endRow = Math.max(endRow, last(block.rowOrigins, print.getFixedFooter().getStartRow(), print.getFixedFooter().getEndRow()));
                endColumn = Math.max(endColumn, last(block.columnOrigins, print.getFixedFooter().getStartColumn(), print.getFixedFooter().getEndColumn()));
            }
            if (endRow >= 0 && endColumn >= 0) range = range(0, endRow, 0, endColumn);
        }
        if (range != null) {
            Merge selected = range;
            boolean content = printable.stream().anyMatch(c -> inside(selected, c.getRow(), c.getColumn()))
                    || sheet.getMerges().stream().anyMatch(m -> inside(selected, m.getStartRow(), m.getStartColumn()))
                    || sheet.getLayers().stream().anyMatch(l -> inside(selected, l.getAnchorRow(), l.getAnchorColumn()))
                    || block.blocks.stream().anyMatch(b -> inside(selected, b.startRow(), b.startColumn()));
            if (!content) range = null;
        }
        List<Integer> breaks = new ArrayList<>(block.breaks);
        for (int row : print.getPageBreakBeforeRows()) {
            int mapped = block.rowOrigins.indexOf(row);
            if (mapped >= 0) breaks.add(mapped);
        }
        Integer footer = print.getFixedFooter() == null ? null
                : first(block.rowOrigins, print.getFixedFooter().getStartRow(), print.getFixedFooter().getEndRow());
        return new ReportPagination(range, block.blocks, breaks.stream().distinct().sorted().toList(), footer, block.dynamicMerges);
    }

    private static boolean inside(Merge range, int row, int column) {
        return row >= range.getStartRow() && row <= range.getEndRow() && column >= range.getStartColumn() && column <= range.getEndColumn();
    }

    static int edge(List<Double> sizes, int start, double length) {
        int end = start;
        while (end < sizes.size() - 1 && length > sizes.get(end) + 0.001) length -= sizes.get(end++);
        return end;
    }
    private static int first(List<Integer> origins, int start, int end) {
        for (int i = 0; i < origins.size(); i++) if (origins.get(i) >= start && origins.get(i) <= end) return i;
        return -1;
    }
    private static int last(List<Integer> origins, int start, int end) {
        for (int i = origins.size() - 1; i >= 0; i--) if (origins.get(i) >= start && origins.get(i) <= end) return i;
        return -1;
    }
    private static Merge range(int r0, int r1, int c0, int c1) {
        Merge range = new Merge(); range.setStartRow(r0); range.setEndRow(r1); range.setStartColumn(c0); range.setEndColumn(c1); return range;
    }

}
