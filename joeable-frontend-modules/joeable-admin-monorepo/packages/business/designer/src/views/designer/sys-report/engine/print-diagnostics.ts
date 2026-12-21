import type {
  Merge,
  ReportDefinition,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';

import { $t } from '@joeable/core/locales';

import { fitWidths } from './batch-layout';
import { checkDetailLayers, editableDetail, widthImpact } from './detail';
import { fontStack } from './fonts';
import { address, contains, PX_PER_MM, rangeAddress } from './grid';
import { validatePrintSettings } from './paper';
import { cellRange, columnWidth, printBounds, printWidth } from './print-width';

export interface PrintFinding {
  title: string;
  reason: string;
  range: Merge;
  layerId?: string;
  regionId?: string;
}
export type PrintFix =
  | { kind: 'fit'; id: string }
  | { kind: 'rotate' | 'trim' };
export type Diagnostics = ReturnType<typeof diagnosePrint>;
export const mm = (n: number) => `${Number(n.toFixed(2))} mm`;
export const percent = (n: number) => `${Math.round(n * 100)}%`;
export function columnName(i: number) {
  return address(0, i).slice(0, -1);
}
export function diagnosePrint(sheet: ReportSheet) {
  const p = sheet.print;
  const manual = p.rangeMode === 'MANUAL' ? p.range : null;
  const footer = p.fixedFooter;
  const widths = Array.from({ length: sheet.columnCount }, (_, i) =>
    columnWidth(sheet, i),
  );
  const sum = (a: number, b: number) =>
    widths.slice(a, b + 1).reduce((n, w) => n + w, 0);
  const findings: PrintFinding[] = [];
  const fixes: PrintFix[] = [];
  // 面板只列前四项，选中图层时仍须准确提示每一个越界对象。
  const omittedLayerIds = new Set<string>();
  let omitted = 0;
  let uncertain =
    !!p.backgroundFileId ||
    sheet.regions.some(
      (r) => r.direction !== 'ROWS' || r.type === 'CROSSTAB',
    ) ||
    Object.values(sheet.rowHiddenExpressions ?? {}).some(Boolean);
  let inRange = !manual;
  let detailEnd = -1;
  let bodyEnd = -1;
  const details = sheet.regions.filter(
    (r) => r.type === 'DETAIL' && r.direction === 'ROWS',
  );
  for (const r of details) detailEnd = Math.max(detailEnd, r.endColumn);
  const edges: PrintFinding[] = [];
  const outsideCells: PrintFinding[] = [];
  const bounds = printBounds(
    sheet,
    (i) => widths[i] ?? 0,
    (kind, r, id) => {
      if (manual) {
        if (
          r.endColumn >= manual.startColumn &&
          r.startColumn <= manual.endColumn &&
          r.endRow >= manual.startRow &&
          r.startRow <= manual.endRow
        )
          inRange = true;
        if (
          !contains(manual, r.startRow, r.startColumn) ||
          !contains(manual, r.endRow, r.endColumn)
        ) {
          if (kind === 'layer' && id) omittedLayerIds.add(id);
          if (omitted++ < 4)
            findings.push({
              title: $t('designer.contentOutsidePrintArea'),
              reason: $t('designer.outsideArea', [
                rangeAddress(r),
                rangeAddress(manual),
              ]),
              range: r,
              layerId: kind === 'layer' ? id : undefined,
            });
        }
      }
      if (kind === 'condition') uncertain = true;
      if (
        kind === 'cell' &&
        detailEnd >= 0 &&
        r.endColumn > detailEnd &&
        outsideCells.length < 4
      ) {
        outsideCells.push({
          title: $t('designer.contentToTheRightOfTheDetails'),
          reason: $t('designer.extendsPrintArea', [rangeAddress(r)]),
          range: r,
        });
      }
      if (kind === 'cell' || kind === 'region')
        bodyEnd = Math.max(bodyEnd, r.endColumn);
      if (
        kind === 'layer' ||
        kind === 'style' ||
        kind === 'merge' ||
        kind === 'condition'
      ) {
        const title = {
          layer: $t('designer.layerExtendsBeyondBody'),
          style: $t('designer.blankCellsWithBordersOrFill'),
          merge: $t('designer.mergeExtendsBeyondBody'),
          condition: $t('designer.conditionalStylesMayExpandTheArea'),
        }[kind];
        edges.push({
          title,
          range: r,
          reason: rangeAddress(r),
          layerId: kind === 'layer' ? id : undefined,
        });
      }
    },
  );
  const range = inRange ? bounds.range : null;
  const total = range ? sum(range.startColumn, range.endColumn) : 0;
  const info = printWidth(p, total);
  const overflow = info.shrunk || info.split;
  let trim: Merge | undefined;
  let footerCrowded = false;
  if (range) {
    const first = range.startColumn;
    const last = range.endColumn;
    const endContent = detailEnd >= 0 ? detailEnd : bodyEnd;
    const extra = sum(bounds.last + 1, last);
    if (footer && footer.endColumn > bounds.last && extra > 0) {
      findings.push({
        title: $t('designer.fixedFooterTooWide'),
        reason: $t('designer.footerEndsAt', [
          rangeAddress(footer),
          columnName(bounds.last),
        ]),
        range: footer,
      });
    }
    if (extra > 0) {
      const from = bounds.last + 1;
      findings.push({
        title: manual
          ? $t('designer.blankSpaceAtRight')
          : $t('designer.trailingBlankColumns'),
        reason: $t('designer.columnsWidth', [
          columnName(from) + (from === last ? '' : `～${columnName(last)}`),
          mm(extra),
        ]),
        range: { ...range, startColumn: from },
      });
      // 仅裁剪自动范围中由表尾引入的空列。指定范围可能是刻意留白。
      if (
        !manual &&
        footer &&
        !uncertain &&
        footer.endRow === range.endRow &&
        !sheet.cells.some((c) => c.column > bounds.last) &&
        sheet.layers.length === 0
      ) {
        trim = { ...range, endColumn: bounds.last };
        fixes.push({ kind: 'trim' });
      }
    }
    if (bounds.first > first && sum(first, bounds.first - 1) > 0)
      findings.push({
        title: $t('designer.leadingBlankSpace'),
        reason: $t('designer.leftSpace', [mm(sum(first, bounds.first - 1))]),
        range: { ...range, endColumn: bounds.first - 1 },
      });
    if (manual && bounds.bottom < manual.endRow && !footer)
      findings.push({
        title: $t('designer.blankSpaceAtBottom'),
        reason: $t('designer.checkWhetherBlankRowsAreNeeded'),
        range: { ...range, startRow: bounds.bottom + 1 },
      });
    for (const issue of edges) {
      const c = issue.range.endColumn;
      if (
        c > last ||
        c < first ||
        c <= endContent ||
        !overflow ||
        issue.range.startRow > range.endRow ||
        issue.range.endRow < range.startRow
      )
        continue;
      issue.reason += $t('designer.extendsToColumn', [
        columnName(c),
        endContent >= first ? `，正文外宽 ${mm(sum(endContent + 1, c))}` : '',
      ]);
      findings.push(issue);
      if (findings.length >= 12) break;
    }
    if (overflow) {
      for (const item of outsideCells)
        if (contains(range, item.range.startRow, item.range.startColumn))
          findings.push(item);
      for (const r of details) {
        const width = sum(r.startColumn, r.endColumn);
        if (width * p.scale > info.available + 0.001)
          findings.push({
            title: $t('designer.detailAreaTooWide'),
            reason: $t('designer.widthOverflow', [
              rangeAddress(r),
              mm(width),
              mm(width - info.available / p.scale),
            ]),
            range: r,
            regionId: r.id,
          });
        if (
          !uncertain &&
          !omitted &&
          sheet.layers.length === 0 &&
          widths.slice(r.startColumn, r.endColumn + 1).every((w) => w > 0)
        )
          fixes.push({ kind: 'fit', id: r.id });
      }
      const widest = widths
        .map((w, i) => ({ w, i }))
        .filter(
          ({ w, i }) =>
            i >= first &&
            i <= last &&
            w > Math.max(30, (total / (last - first + 1)) * 1.4),
        )
        .toSorted((a, b) => b.w - a.w);
      for (const { w, i } of widest.slice(0, 3)) {
        const region = details.find(
          (r) => i >= r.startColumn && i <= r.endColumn,
        );
        const row = region?.startRow ?? range.startRow;
        const label = sheet.cells.find(
          (c) => c.column === i && c.row === row - 1,
        )?.value;
        findings.push({
          title: $t('designer.wideColumn', [columnName(i)]),
          reason: $t('designer.adjustableWidth', [
            (label ? `${String(label)} · ` : '') + mm(w),
          ]),
          range: cellRange(row, i),
        });
      }
      if (findings.length === 0)
        findings.push({
          title: info.split
            ? $t('designer.horizontalPageBreaksLikely')
            : $t('designer.totalWidthExceedsAvailableSpace'),
          reason: $t('designer.adjustColumnWidthsMarginsOrOrientation'),
          range,
        });
      if (p.width < p.height && !uncertain && !omitted)
        fixes.push({ kind: 'rotate' });
    }
    if (footer) {
      const height = (a: number, b: number) => {
        let h = 0;
        for (let i = a; i <= b; i++)
          if (!sheet.hiddenRows?.[i]) h += sheet.rowHeights[i] ?? 7;
        return h;
      };
      const h = height(footer.startRow, footer.endRow);
      const room =
        (p.height - p.marginTop - p.marginBottom) / info.scale -
        height(range.startRow, range.startRow + p.repeatHeaderRows - 1);
      if (
        h > room ||
        h +
          height(
            Math.max(range.startRow, footer.startRow - 1),
            footer.startRow - 1,
          ) >
          room
      ) {
        footerCrowded = true;
        findings.push({
          title: $t('designer.insufficientSpaceForFinalFooter'),
          reason: $t('designer.footerSpace', [mm(h)]),
          range: footer,
        });
      }
    }
  }
  const blank =
    (!range || !total) &&
    !(p.backgroundFileId && p.printBackgroundImage !== false);
  const status = (() => {
    if (omitted) {
      return $t('designer.contentOutsidePrintArea');
    }
    if (blank) {
      return $t('designer.noPrintableContent');
    }
    if (info.split) {
      return $t('designer.horizontalPageBreaksLikely');
    }
    return $t('designer.printEstimate', [
      percent(info.scale),
      info.shrunk && info.scale < 0.8 ? $t('designer.smallTextWarning') : '',
    ]);
  })();
  return {
    ...info,
    footerCrowded,
    range,
    trim,
    omitted,
    omittedLayerIds,
    blank,
    uncertain,
    findings,
    fixes,
    widths,
    status,
    warning: overflow || findings.length > 0,
  };
}

export function proposePrintFix(
  d: ReportDefinition,
  s: ReportSheet,
  fix: PrintFix,
  info = diagnosePrint(s),
) {
  if (
    !info.fixes.some(
      (f) =>
        f.kind === fix.kind &&
        (fix.kind !== 'fit' || (f.kind === 'fit' && f.id === fix.id)),
    )
  )
    throw new Error($t('designer.checkPrintAreaDynamicContentOrLayers'));
  const next = { ...s, print: { ...s.print } };
  const p = next.print;
  let change: string;
  if (fix.kind === 'trim' && info.trim && p.fixedFooter) {
    p.rangeMode = 'MANUAL';
    p.range = info.trim;
    p.fixedFooter = { ...p.fixedFooter, endColumn: p.range.endColumn };
    change = $t('designer.trimFooter', [
      rangeAddress(p.range),
      rangeAddress(p.fixedFooter),
    ]);
  } else if (fix.kind === 'rotate') {
    [p.width, p.height] = [p.height, p.width];
    change = $t('designer.switchLandscape', [p.width, p.height]);
  } else if (fix.kind === 'fit') {
    const { region, range, request } = editableDetail(d, s, fix.id);
    const start = region.startColumn + Number(request.serial);
    const old = info.widths.slice(start, region.endColumn + 1);
    const room =
      info.available / p.scale - info.total + old.reduce((a, b) => a + b, 0);
    const widths = fitWidths(old, room);
    next.columnWidths = { ...s.columnWidths };
    widths.forEach((w, i) => (next.columnWidths[start + i] = w));
    checkDetailLayers(next, range);
    const impacts = widthImpact(s, range, start, region.endColumn);
    change = $t('designer.resizeColumns', [
      impacts.length > 0
        ? `整列调整会影响 ${impacts.slice(0, 6).join('、')} 等位置。`
        : '',
      rangeAddress(region),
      widths
        .map((w, i) => `${columnName(start + i)} ${old[i]} → ${mm(w)}`)
        .join('，'),
    ]);
  } else throw new Error($t('designer.autoFitUnavailableForThisRange'));
  validatePrintSettings(next);
  const after = diagnosePrint(next);
  if (
    after.omitted > info.omitted ||
    after.scale < info.scale ||
    after.blank ||
    after.footerCrowded
  )
    throw new Error($t('designer.adjustmentMayOmitContentOrLeaveToo'));
  return { next, after, change };
}

// 仅在打开诊断面板时测量静态不换行文字。绑定内容随数据展开，由预览页执行实际检查。
export function checkStaticText(
  sheet: ReportSheet,
  info: Diagnostics,
  ctx: {
    font: string;
    fontKerning: string;
    measureText(text: string): { width: number };
  },
) {
  const result: PrintFinding[] = [];
  if (!info.range) return result;
  const merges = new Map(
    sheet.merges.map((r) => [address(r.startRow, r.startColumn), r]),
  );
  for (const c of sheet.cells) {
    if (
      c.style.wrap !== false ||
      c.binding ||
      c.expression ||
      c.hidden ||
      c.diagonal ||
      sheet.hiddenRows?.[c.row] ||
      sheet.hiddenColumns?.[c.column] ||
      !contains(info.range, c.row, c.column) ||
      !String(c.value ?? '')
    )
      continue;
    const pos = address(c.row, c.column);
    const r = merges.get(pos) ?? cellRange(c.row, c.column);
    const w = info.widths
      .slice(c.column, r.endColumn + 1)
      .reduce((a, b) => a + b, 0);
    let h = 0;
    for (let row = c.row; row <= r.endRow; row++)
      h += sheet.rowHeights[row] ?? 7;
    const s = c.style;
    const lines = String(c.value).split(/\r?\n/);
    ctx.font = `${
      (s.italic ? 'italic ' : '') +
      (s.bold ? '700 ' : '400 ') +
      ((s.fontSize * 96) / 72) * info.scale
    }px ${fontStack(s.fontFamily)}`;
    ctx.fontKerning = 'none';
    if (
      ((lines.length * s.fontSize * 25.4) / 72) * 1.3 + 1.5 > h + 0.01 ||
      lines.some(
        (line) =>
          ctx.measureText(line).width >
          (w * info.scale - 1.4) * PX_PER_MM + 0.01,
      )
    ) {
      result.push({
        title: $t('designer.textMayBeClipped'),
        reason: $t('designer.noWrap', [pos]),
        range: r,
      });
      if (result.length >= 5) break;
    }
  }
  return result;
}
