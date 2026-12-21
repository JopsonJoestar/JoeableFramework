import type {
  Merge,
  PrintSettings,
  ReportCell,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';

export function printWidth(p: PrintSettings, total: number) {
  const available = p.width - p.marginLeft - p.marginRight;
  const scale =
    p.fitWidth === false || !total
      ? p.scale
      : Math.min(p.scale, available / total);
  const excess = Math.max(0, total - available / p.scale);
  return {
    available,
    total,
    scale,
    excess,
    split: total * scale > available + 0.001,
    shrunk: scale < p.scale - 1e-9,
  };
}

// 与 ReportPaginationBuilder 的 printable 判定对齐，0、false 和空值绑定都占用打印范围。
export function hasPrintContent(c: ReportCell) {
  return !!(
    String(c.value ?? '') !== '' ||
    c.binding ||
    (c.expression !== null && c.expression !== undefined) ||
    c.hidden ||
    c.hiddenExpression?.trim() ||
    c.diagonal
  );
}
export function hasPrintStyle(c: ReportCell) {
  const s = c.style;
  return (
    (s.borders === null || s.borders === undefined
      ? s.border
      : Object.keys(s.borders).length > 0) ||
    !!(s.background && s.background.toLowerCase() !== '#ffffff')
  );
}
export function edge(
  start: number,
  length: number,
  count: number,
  size: (i: number) => number,
) {
  let end = start;
  while (end < count - 1 && length > size(end) + 0.001) length -= size(end++);
  return end;
}
export function columnWidth(s: ReportSheet, i: number) {
  return s.hiddenColumns?.[i] ? 0 : (s.columnWidths[i] ?? 22);
}
export function cellRange(row: number, column: number): Merge {
  return { startRow: row, endRow: row, startColumn: column, endColumn: column };
}
export type PrintSource =
  | 'cell'
  | 'condition'
  | 'layer'
  | 'merge'
  | 'region'
  | 'style';
// 在模板坐标内收集占用边界。批量维护只排除即将替换的旧区域。
export function printBounds(
  sheet: ReportSheet,
  widthAt: (i: number) => number,
  visit?: (kind: PrintSource, range: Merge, id?: string) => void,
  replace?: { old?: Merge; next: Merge },
) {
  let bottom = -1;
  let first = Infinity;
  let last = -1;
  function include(kind: PrintSource, r: Merge, id?: string) {
    first = Math.min(first, r.startColumn);
    last = Math.max(last, r.endColumn);
    bottom = Math.max(bottom, r.endRow);
    visit?.(kind, r, id);
  }
  const old = replace?.old;
  for (const c of sheet.cells) {
    if (sheet.hiddenRows?.[c.row] || sheet.hiddenColumns?.[c.column]) continue;
    if (
      old &&
      replace &&
      c.row >= replace.next.startRow &&
      c.row <= old.endRow &&
      c.column >= old.startColumn &&
      c.column <= old.endColumn
    )
      continue;
    const content = hasPrintContent(c);
    if (!content && !hasPrintStyle(c) && c.conditions.length === 0) continue;
    include(
      (() => {
        if (content) {
          return 'cell';
        }
        if (hasPrintStyle(c)) {
          return 'style';
        }
        return 'condition';
      })(),
      cellRange(c.row, c.column),
      c.id,
    );
  }
  for (const m of sheet.merges)
    if (
      !sheet.hiddenRows?.[m.startRow] &&
      !sheet.hiddenColumns?.[m.startColumn]
    )
      include('merge', m);
  for (const r of sheet.regions) {
    if (r === old) continue;
    const span = {
      startRow: r.startRow,
      endRow: r.endRow,
      startColumn: r.startColumn,
      endColumn: r.endColumn,
    };
    while (span.startRow <= span.endRow && sheet.hiddenRows?.[span.startRow])
      span.startRow++;
    while (span.startRow <= span.endRow && sheet.hiddenRows?.[span.endRow])
      span.endRow--;
    while (
      span.startColumn <= span.endColumn &&
      sheet.hiddenColumns?.[span.startColumn]
    )
      span.startColumn++;
    while (
      span.startColumn <= span.endColumn &&
      sheet.hiddenColumns?.[span.endColumn]
    )
      span.endColumn--;
    if (span.startRow <= span.endRow && span.startColumn <= span.endColumn)
      include('region', span, r.id);
  }
  if (replace) include('region', replace.next);
  for (const l of sheet.layers) {
    if (
      sheet.hiddenRows?.[l.anchorRow] ||
      sheet.hiddenColumns?.[l.anchorColumn]
    )
      continue;
    include(
      'layer',
      {
        startColumn: l.anchorColumn,
        startRow: l.anchorRow,
        endColumn: edge(
          l.anchorColumn,
          l.width + l.offsetX,
          Math.max(sheet.columnCount, (replace?.next.endColumn ?? -1) + 1),
          (i) =>
            sheet.hiddenColumns?.[i]
              ? (sheet.columnWidths[i] ?? 22)
              : widthAt(i),
        ),
        endRow: edge(
          l.anchorRow,
          l.height + l.offsetY,
          sheet.rowCount,
          (i) => sheet.rowHeights[i] ?? 7,
        ),
      },
      l.id,
    );
  }
  const footer = sheet.print.fixedFooter;
  const range =
    sheet.print.rangeMode === 'MANUAL'
      ? sheet.print.range
      : {
          startRow: 0,
          startColumn: 0,
          endRow: Math.max(bottom, footer?.endRow ?? -1),
          endColumn: Math.max(last, footer?.endColumn ?? -1),
        };
  return { first, last, bottom, range: last < 0 ? null : (range ?? null) };
}
