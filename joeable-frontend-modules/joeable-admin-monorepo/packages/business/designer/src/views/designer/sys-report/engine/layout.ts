import type {
  ExpandedReport,
  LayoutPage,
  Merge,
  PageLayout,
  ReportCell,
  ReportDraftPreviewResult,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';

import { $t } from '@joeable/core/locales';

import { fontStack } from './fonts';
import { formatText } from './formats';
import { contains, PX_PER_MM } from './grid';
import { printWidth } from './print-width';
import { requiredValue } from './required-value';
export function autoFitSizes(
  sheet: ReportSheet,
  range: Merge,
  row: boolean,
  context?: CanvasRenderingContext2D,
  labels: Record<string, string> = {},
) {
  const ctx = context ?? document.createElement('canvas').getContext('2d');
  if (!ctx) throw new Error($t('designer.theBrowserCouldNotMeasureText'));
  const sizes: Record<number, number> = {};
  for (
    let index = row ? range.startRow : range.startColumn;
    index <= (row ? range.endRow : range.endColumn);
    index++
  ) {
    let size = 2;
    for (const cell of sheet.cells) {
      const label = cell.binding ? labels[cell.binding.fieldId] : undefined;
      if ((cell.binding && !label) || cell.expression || covered(sheet, cell))
        continue;
      const merge = sheet.merges.find(
        (m) => m.startRow === cell.row && m.startColumn === cell.column,
      );
      if ((row ? (merge?.endRow ?? cell.row) : cell.column) !== index) continue;
      // shortcut: 自动列宽不展开跨列合并，合并内容由自动行高适配。
      if (!row && merge && merge.endColumn !== merge.startColumn) continue;
      const s = cell.style;
      ctx.font = `${s.italic ? 'italic ' : ''}${s.bold ? '700' : '400'} ${(s.fontSize * 96) / 72}px ${fontStack(s.fontFamily)}`;
      ctx.fontKerning = 'none';
      const text = label ?? formatText(String(cell.value ?? ''), s.format);
      let measured;
      if (row) {
        let width = 0;
        for (
          let col = cell.column;
          col <= (merge?.endColumn ?? cell.column);
          col++
        )
          width += sheet.columnWidths[col] ?? 22;
        const lines = wrapText(
          text,
          Math.max(1, (width - 1.4) * PX_PER_MM),
          (v) => (s.wrap === false ? 0 : ctx.measureText(v).width),
        );
        let preceding = 0;
        for (let r = cell.row; r < index; r++)
          preceding += sheet.rowHeights[r] ?? 7;
        measured =
          ((lines.length * s.fontSize * 25.4) / 72) * 1.3 + 1.5 - preceding;
      } else
        measured =
          Math.max(
            ...text
              .split('\n')
              .map((v) => ctx.measureText(v).width / PX_PER_MM),
          ) + (label ? 3.2 : 1.4);
      size = Math.max(size, measured);
    }
    if (size > 500)
      throw new Error(
        $t('designer.largeAutoSize', [
          row ? $t('designer.row') : $t('designer.column'),
          index + 1,
        ]),
      );
    sizes[index] = Math.ceil(size * 100) / 100;
  }
  return sizes;
}
export function wrapText(
  text: string,
  width: number,
  measure: (text: string) => number,
): string[] {
  const lines: string[] = [];
  for (const paragraph of text.replaceAll('\r', '').split('\n')) {
    let line = '';
    for (const char of paragraph) {
      if (line && measure(line + char) > width) {
        lines.push(line);
        line = '';
      }
      line += char;
    }
    lines.push(line);
  }
  return lines;
}
export function dimensions(sheet: ReportSheet) {
  return {
    rows: Array.from(
      { length: sheet.rowCount },
      (_, i) => sheet.rowHeights[i] ?? 7,
    ),
    cols: Array.from(
      { length: sheet.columnCount },
      (_, i) => sheet.columnWidths[i] ?? 22,
    ),
  };
}
export function covered(sheet: ReportSheet, cell: ReportCell) {
  return sheet.merges.some(
    (m) =>
      contains(m, cell.row, cell.column) &&
      (m.startRow !== cell.row || m.startColumn !== cell.column),
  );
}
const sum = (values: number[], start = 0, end = values.length) =>
  values.slice(start, end).reduce((a, b) => a + b, 0);
function slices(
  values: number[],
  limit: number,
  merges: Array<[number, number]>,
  location: string,
  start = 0,
  stop = values.length,
  breaks: number[] = [],
): Array<[number, number]> {
  const result: Array<[number, number]> = [];
  let i = start;
  while (i < stop) {
    const begin = i;
    let used = 0;
    while (i < stop) {
      if (i > begin && breaks.includes(i)) break;
      let end = i;
      let previous;
      do {
        previous = end;
        for (const [a, b] of merges) if (a <= end && b >= i && b > end) end = b;
      } while (end !== previous);
      if (end >= stop)
        throw new Error(
          $t('designer.pageBoundary', [location, i + 1, end + 1]),
        );
      const size = sum(values, i, end + 1);
      if (used + size > limit + 0.001) {
        if (i === begin)
          throw new Error(
            $t('designer.pageOverflow', [location, i + 1, end + 1]),
          );
        break;
      }
      used += size;
      i = end + 1;
    }
    result.push([begin, i]);
  }
  return result;
}
export function paginate(
  report: ExpandedReport,
  chartImages: Record<string, string> = {},
  context?: CanvasRenderingContext2D,
  clipped?: Set<string>,
): PageLayout {
  return {
    runId: report.runId,
    pages: paginatePages(report, chartImages, context, false, clipped),
  };
}
export function paginatePages(
  report: ReportDraftPreviewResult,
  chartImages: Record<string, string> = {},
  context?: CanvasRenderingContext2D,
  includeBlank = false,
  clipped?: Set<string>,
): LayoutPage[] {
  const ctx = context ?? document.createElement('canvas').getContext('2d');
  if (!ctx) throw new Error($t('designer.theBrowserCouldNotMeasureText'));
  const pages: LayoutPage[] = [];
  for (const sheet of report.sheets) {
    const p = sheet.print;
    const metadata = report.pagination?.[sheet.sysReportSheetId];
    if (!metadata)
      throw new Error($t('designer.theSnapshotVersionExpiredRunAgain'));
    const range = metadata.range;
    if (!range) {
      if (
        includeBlank ||
        (p.backgroundFileId && p.printBackgroundImage !== false)
      )
        pages.push({
          sheetId: sheet.sysReportSheetId,
          width: p.width,
          height: p.height,
          scale: p.scale,
          items: [],
        });
      continue;
    }
    const { startRow, endRow, startColumn, endColumn } = range;
    const { rows, cols } = dimensions(sheet);
    const { available: availableWidth, scale } = printWidth(
      p,
      sum(cols, startColumn, endColumn + 1),
    );
    if (scale < 0.05)
      throw new Error($t('designer.tooManyColumnsToFitLegiblySplit'));
    const lines = new Map<string, string[]>();
    const visibleCells: ReportCell[] = [];
    const merges = new Map(
      sheet.merges.map((m) => [`${m.startRow}:${m.startColumn}`, m]),
    );
    const dynamicById = new Map(
      metadata.dynamicMerges?.map((m) => [m.elementId, m]),
    );
    const measured = new Map<string, string[]>();
    let lastFont = '';
    for (const cell of sheet.cells) {
      if (!contains(range, cell.row, cell.column) || covered(sheet, cell))
        continue;
      visibleCells.push(cell);
      const merge = merges.get(`${cell.row}:${cell.column}`);
      const width =
        sum(cols, cell.column, (merge?.endColumn ?? cell.column) + 1) * scale;
      const s = cell.style;
      const font = `${
        (s.italic ? 'italic ' : '') +
        (s.bold ? '700 ' : '400 ') +
        ((s.fontSize * 96) / 72) * scale
      }px ${fontStack(s.fontFamily)}`;
      const key = JSON.stringify([
        font,
        width,
        s.wrap !== false,
        String(cell.value ?? ''),
      ]);
      let wrapped = measured.get(key);
      if (!wrapped) {
        if (lastFont !== font) {
          ctx.font = font;
          ctx.fontKerning = 'none';
          lastFont = font;
        }
        wrapped = wrapText(
          String(cell.value ?? ''),
          Math.max(1, (width - 1.4) * PX_PER_MM),
          (value) => (s.wrap === false ? 0 : ctx.measureText(value).width),
        );
        if (measured.size < 2048) measured.set(key, wrapped);
      }
      lines.set(cell.id, wrapped);
      const height = ((wrapped.length * s.fontSize * 25.4) / 72) * 1.3 + 1.5;
      const last = merge?.endRow ?? cell.row;
      const current = sum(rows, cell.row, last + 1);
      if (
        clipped &&
        s.wrap === false &&
        cell.value !== null &&
        cell.value !== undefined &&
        String(cell.value) !== ''
      ) {
        if (lastFont !== font) {
          ctx.font = font;
          ctx.fontKerning = 'none';
          lastFont = font;
        }
        if (
          height > current + 0.01 ||
          wrapped.some(
            (line) =>
              ctx.measureText(line).width > (width - 1.4) * PX_PER_MM + 0.01,
          )
        )
          clipped.add(cell.id);
      }
      if (s.wrap !== false && height > current)
        rows[last] = (rows[last] ?? 7) + height - current;
    }
    const header = Math.min(startRow + p.repeatHeaderRows, endRow + 1);
    if (sheet.merges.some((m) => m.startRow < header && m.endRow >= header))
      throw new Error($t('designer.mergedRangesCannotCrossTheHeaderAnd'));
    const headerHeight = sum(rows, startRow, header) * scale;
    const bodyHeight = p.height - p.marginTop - p.marginBottom - headerHeight;
    if (bodyHeight <= 2)
      throw new Error($t('designer.theRepeatedHeaderFillsAPage'));
    const footer = metadata.footerStartRow ?? endRow + 1;
    const blocks: Array<[number, number]> = [
      ...sheet.merges
        .filter((m) => contains(range, m.startRow, m.startColumn))
        .map((m): [number, number] => [m.startRow, m.endRow]),
      ...metadata.blocks
        .filter(
          (b) =>
            b.startColumn <= endColumn &&
            b.endColumn >= startColumn &&
            b.endRow >= header &&
            b.startRow < footer,
        )
        .map((b): [number, number] => [b.startRow, b.endRow]),
    ];
    const edge = (sizes: number[], start: number, length: number) => {
      let end = start;
      while (
        end < sizes.length - 1 &&
        length > requiredValue(sizes[end]) + 0.001
      )
        length -= requiredValue(sizes[end++]);
      return end;
    };
    for (const layer of sheet.layers.filter((l) =>
      contains(range, l.anchorRow, l.anchorColumn),
    ))
      blocks.push([
        layer.anchorRow,
        edge(rows, layer.anchorRow, layer.offsetY + layer.height),
      ]);
    const capacity = bodyHeight / scale;
    const rowSlices = slices(
      rows,
      capacity,
      blocks,
      $t('designer.sheetRows', [sheet.sheetName]),
      header,
      footer,
      metadata.breakBeforeRows,
    );
    if (rowSlices.length === 0) rowSlices.push([header, header]);
    const footerHeight = sum(rows, footer, endRow + 1);
    if (footerHeight > capacity)
      throw new Error($t('designer.footerOverflow', [sheet.sheetName]));
    const last = requiredValue(rowSlices.at(-1));
    if (sum(rows, last[0], last[1]) + footerHeight > capacity + 0.001) {
      let split = last[1];
      while (split > last[0]) {
        let previous = split - 1;
        let old;
        do {
          old = previous;
          for (const [a, b] of blocks)
            if (a < previous && b >= previous && a < split) previous = a;
        } while (old !== previous);
        if (sum(rows, previous, last[1]) + footerHeight > capacity + 0.001)
          break;
        split = previous;
      }
      rowSlices.push([split, last[1]]);
      last[1] = split;
      if (last[0] === last[1]) rowSlices.splice(-2, 1);
    }
    const colSlices = slices(
      cols,
      availableWidth / scale,
      sheet.merges
        .filter((m) => contains(range, m.startRow, m.startColumn))
        .map((m) => [m.startColumn, m.endColumn]),
      $t('designer.sheetColumns', [sheet.sheetName]),
      startColumn,
      endColumn + 1,
    );
    for (const layer of sheet.layers.filter((l) =>
      contains(range, l.anchorRow, l.anchorColumn),
    )) {
      const end = edge(cols, layer.anchorColumn, layer.offsetX + layer.width);
      if (
        colSlices.some(
          ([a, b]) =>
            layer.anchorColumn >= a && layer.anchorColumn < b && end >= b,
        )
      )
        throw new Error($t('designer.layerCrossing', [sheet.sheetName]));
    }
    for (const [c0, c1] of colSlices)
      for (const [sliceIndex, [r0, r1]] of rowSlices.entries()) {
        const isLast = sliceIndex === rowSlices.length - 1;
        const left =
          p.marginLeft +
          (p.centerHorizontally
            ? (availableWidth - sum(cols, c0, c1) * scale) / 2
            : 0);
        const page: LayoutPage = {
          sheetId: sheet.sysReportSheetId,
          width: p.width,
          height: p.height,
          scale,
          items: [],
        };
        const rowY = (r: number) =>
          r >= footer
            ? p.height - p.marginBottom - sum(rows, r, endRow + 1) * scale
            : p.marginTop +
              (r < header
                ? sum(rows, startRow, r)
                : sum(rows, startRow, header) + sum(rows, r0, r)) *
                scale;
        for (const cell of visibleCells) {
          const dynamic = dynamicById.get(cell.id);
          const fragmentStart = dynamic
            ? Math.max(dynamic.startRow, r0)
            : cell.row;
          const fragmentEnd = dynamic
            ? Math.min(dynamic.endRow, r1 - 1)
            : cell.row;
          if (
            cell.column < c0 ||
            cell.column >= c1 ||
            !contains(range, cell.row, cell.column) ||
            !(
              cell.row < header ||
              (dynamic
                ? fragmentStart <= fragmentEnd
                : cell.row >= r0 && cell.row < r1) ||
              (isLast && cell.row >= footer)
            )
          )
            continue;
          const merge = merges.get(`${cell.row}:${cell.column}`);
          if (
            dynamic &&
            cell.style.wrap !== false &&
            sum(rows, fragmentStart, fragmentEnd + 1) + 0.001 <
              (((lines.get(cell.id)?.length ?? 1) *
                cell.style.fontSize *
                25.4) /
                72) *
                1.3 +
                1.5
          )
            throw new Error(
              $t('designer.mergedLabelOverflow', [sheet.sheetName]),
            );
          page.items.push({
            elementId: cell.id,
            ...(dynamic
              ? { fragmentStartRow: fragmentStart, fragmentEndRow: fragmentEnd }
              : {}),
            x: left + sum(cols, c0, cell.column) * scale,
            y: rowY(fragmentStart),
            width:
              sum(cols, cell.column, (merge?.endColumn ?? cell.column) + 1) *
              scale,
            height:
              sum(
                rows,
                fragmentStart,
                (dynamic ? fragmentEnd : (merge?.endRow ?? cell.row)) + 1,
              ) * scale,
            lines: lines.get(cell.id) ?? [''],
          });
        }
        for (const layer of sheet.layers.toSorted(
          (a, b) => a.zIndex - b.zIndex,
        )) {
          if (
            layer.anchorColumn < c0 ||
            layer.anchorColumn >= c1 ||
            !(
              (layer.anchorRow >= r0 && layer.anchorRow < r1) ||
              (layer.anchorRow >= startRow && layer.anchorRow < header) ||
              (isLast && layer.anchorRow >= footer && layer.anchorRow <= endRow)
            )
          )
            continue;
          const item = {
            elementId: layer.id,
            x:
              left +
              (sum(cols, c0, layer.anchorColumn) + layer.offsetX) * scale,
            y: rowY(layer.anchorRow) + layer.offsetY * scale,
            width: layer.width * scale,
            height: layer.height * scale,
            lines:
              layer.type === 'TEXT'
                ? (layer.text ?? '').replaceAll('\r', '').split('\n')
                : [],
            image: layer.type === 'CHART' ? chartImages[layer.id] : undefined,
          };
          if (
            item.x < 0 ||
            item.y < 0 ||
            item.x + item.width > p.width ||
            item.y + item.height > p.height
          )
            throw new Error($t('designer.aLayerExtendsPastThePageAdjust'));
          page.items.push(item);
        }
        pages.push(page);
        if (pages.length > 500)
          throw new Error($t('designer.theReportExceeds500Pages'));
      }
  }
  if (pages.length === 0)
    throw new Error($t('designer.addPrintableContentOrSetThePrint'));
  return pages;
}
