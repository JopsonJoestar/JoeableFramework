import type {
  Merge,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';
import type { BatchRequest } from './batch';

import { $t } from '@joeable/core/locales';

import { contains } from './grid';
import { printBounds, printWidth } from './print-width';

export function batchPrint(sheet: ReportSheet, request: BatchRequest) {
  const print = { ...sheet.print };
  if (request.rotate) {
    const width = print.width;
    print.width = print.height;
    print.height = width;
  }
  return print;
}

// 仅估算当前设计宽度。隐藏列、手动范围以及起始列之前的留白均影响实际缩放。
export function batchEstimate(
  sheet: ReportSheet,
  request: BatchRequest,
  range: Merge,
) {
  const p = batchPrint(sheet, request);
  const available = p.width - p.marginLeft - p.marginRight;
  const manual = p.rangeMode === 'MANUAL' ? p.range : null;
  const outside =
    !!manual &&
    (!contains(manual, range.startRow, range.startColumn) ||
      !contains(manual, range.endRow, range.endColumn));
  const first = manual?.startColumn ?? 0;

  const widths = request.fields.map((f, i) => {
    const width = request.autoWidth
      ? f.width
      : (sheet.columnWidths[range.startColumn + Number(request.serial) + i] ??
        22);
    if (
      width === null ||
      width === undefined ||
      !Number.isFinite(width) ||
      width < 2 ||
      width > 500
    )
      throw new Error($t('designer.useColumnWidthsFrom2To500'));
    return width;
  });
  const proposed = request.serial
    ? [
        request.autoWidth ? 12 : (sheet.columnWidths[range.startColumn] ?? 22),
        ...widths,
      ]
    : widths;
  function widthAt(i: number) {
    if (sheet.hiddenColumns?.[i]) return 0;
    return proposed[i - range.startColumn] ?? sheet.columnWidths[i] ?? 22;
  }
  const old = sheet.regions.find((r) => r.id === request.regionId);
  const last =
    manual?.endColumn ??
    printBounds(sheet, widthAt, undefined, { old, next: range }).range
      ?.endColumn ??
    range.endColumn;
  let detail = 0;
  let fixed = 0;
  let total = 0;
  for (let i = first; i <= last; i++) {
    const width = widthAt(i);
    total += width;
    if (i < range.startColumn + Number(request.serial) || i > range.endColumn)
      fixed += width;
  }
  for (let i = range.startColumn; i <= range.endColumn; i++)
    detail += widthAt(i);
  const { scale, split } = printWidth(p, total);
  const room = available / p.scale - fixed;
  const hidden = proposed.some(
    (_, i) => sheet.hiddenColumns?.[range.startColumn + i],
  );
  const canFit =
    !outside && !hidden && room >= widths.length * 2 && widths.length > 0;

  return {
    available,
    total,
    detail,
    scale,
    split,
    room,
    canFit,
    hidden,
    outside,
    widths,
    print: p,
  };
}

export function fitWidths(widths: number[], room: number) {
  const total = widths.reduce((a, b) => a + b, 0);
  if (widths.length === 0 || room < widths.length * 2)
    throw new Error(
      $t('designer.insufficientPaperWidthChangeOrientationOrUse'),
    );
  if (total <= room) return [...widths];
  // 每列至少两毫米，向下取整，舍入后也不能再产生横向分页。
  return widths.map(
    (w) =>
      Math.floor(
        (2 +
          ((w - 2) * (room - widths.length * 2)) /
            (total - widths.length * 2)) *
          100,
      ) / 100,
  );
}
