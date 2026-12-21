package com.joeableframework.admin.modules.designer.domain.dto.record;

import java.util.List;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.Merge;

/** 服务端展开后生成的可信打印边界；不作为模板输入持久化。 */
public record ReportPagination(Merge range, List<Span> blocks, List<Integer> breakBeforeRows, Integer footerStartRow,
                               List<DynamicSpan> dynamicMerges) {
    public ReportPagination(Merge range, List<Span> blocks, List<Integer> breaks, Integer footer) {
        this(range, blocks, breaks, footer, List.of());
    }
    public record Span(int startRow, int endRow, int startColumn, int endColumn) {}
    public record DynamicSpan(int startRow, int endRow, int startColumn, int endColumn, String elementId) {}
}
