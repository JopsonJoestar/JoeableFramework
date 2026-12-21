import type {
  Merge,
  PrintSettings,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';

import { $t } from '@joeable/core/locales';

import { PrintValidationError } from './issues';

export function validatePrintSettings(sheet: ReportSheet) {
  const print = sheet.print;
  if (
    ![print.width, print.height].every(
      (value) => Number.isFinite(value) && value >= 20 && value <= 1000,
    )
  )
    throw new PrintValidationError(
      sheet.sysReportSheetId,
      'paper',
      $t('designer.usePaperSizesFrom20To1'),
    );
  if (!Number.isFinite(print.scale) || print.scale < 0.1 || print.scale > 2)
    throw new PrintValidationError(
      sheet.sysReportSheetId,
      'scale',
      $t('designer.useAScaleFrom10To200'),
    );
  if (
    ![
      print.marginTop,
      print.marginBottom,
      print.marginLeft,
      print.marginRight,
    ].every((value) => Number.isFinite(value) && value >= 0 && value <= 100) ||
    print.marginTop + print.marginBottom >= print.height - 10 ||
    print.marginLeft + print.marginRight >= print.width - 10
  )
    throw new PrintValidationError(
      sheet.sysReportSheetId,
      'margin',
      $t('designer.marginsExceedThePaperSize'),
    );
  const validRange = (range: Merge) =>
    range.startRow >= 0 &&
    range.endRow >= range.startRow &&
    range.endRow < sheet.rowCount &&
    range.startColumn >= 0 &&
    range.endColumn >= range.startColumn &&
    range.endColumn < sheet.columnCount;
  const intersects = (a: Merge, b: Merge) =>
    a.startRow <= b.endRow &&
    a.endRow >= b.startRow &&
    a.startColumn <= b.endColumn &&
    a.endColumn >= b.startColumn;
  const encloses = (a: Merge, b: Merge) =>
    a.startRow <= b.startRow &&
    a.endRow >= b.endRow &&
    a.startColumn <= b.startColumn &&
    a.endColumn >= b.endColumn;
  const area = print.rangeMode === 'MANUAL' ? print.range : null;
  if (print.rangeMode === 'MANUAL' && (!area || !validRange(area)))
    throw new PrintValidationError(
      sheet.sysReportSheetId,
      'range',
      $t('designer.setAValidPrintArea'),
    );
  if (
    area &&
    [...sheet.merges, ...sheet.regions].some(
      (range) => intersects(area, range) && !encloses(area, range),
    )
  )
    throw new PrintValidationError(
      sheet.sysReportSheetId,
      'range',
      $t('designer.printCompleteMergesAndDynamicRegions'),
    );
  const first = area?.startRow ?? 0;
  const footer = print.fixedFooter;
  const end = area?.endRow ?? footer?.endRow ?? sheet.rowCount - 1;
  const headerEnd = first + print.repeatHeaderRows;
  if (headerEnd > end + 1)
    throw new PrintValidationError(
      sheet.sysReportSheetId,
      'repeat',
      $t('designer.repeatedHeaderExtendsBeyondThePrintArea'),
    );
  if (sheet.regions.some((r) => r.endRow >= first && r.startRow < headerEnd))
    throw new PrintValidationError(
      sheet.sysReportSheetId,
      'repeat',
      $t('designer.repeatedHeadersCannotContainDynamicRegions'),
    );
  if (
    footer &&
    (!validRange(footer) ||
      footer.endRow !== end ||
      footer.startRow < headerEnd ||
      footer.startColumn !== (area?.startColumn ?? 0) ||
      footer.endColumn !== (area?.endColumn ?? sheet.columnCount - 1) ||
      sheet.regions.some((r) => intersects(footer, r)) ||
      sheet.merges.some((r) => intersects(footer, r) && !encloses(footer, r)))
  )
    throw new PrintValidationError(
      sheet.sysReportSheetId,
      'fixed',
      $t('designer.useConsecutiveFullRowsAtTheEnd'),
    );
  for (const row of print.pageBreakBeforeRows ?? []) {
    if (
      row < first ||
      row > end ||
      (row !== first &&
        (row < headerEnd || (footer && row >= footer.startRow))) ||
      [...sheet.merges, ...sheet.regions].some(
        (r) => row > r.startRow && row <= r.endRow,
      )
    )
      throw new PrintValidationError(
        sheet.sysReportSheetId,
        'pagination',
        $t('designer.chooseABreakInsideTheAreaOutside'),
      );
  }
  for (const region of sheet.regions)
    if (
      region.paddingMode &&
      region.paddingMode !== 'NONE' &&
      (region.type !== 'DETAIL' ||
        region.direction !== 'ROWS' ||
        sheet.regions.some((r) => r.parentId === region.id) ||
        !Number.isInteger(region.paddingCount ?? 10) ||
        (region.paddingCount ?? 10) < 1 ||
        (region.paddingCount ?? 10) > 10_000)
    )
      throw new PrintValidationError(
        sheet.sysReportSheetId,
        'padding',
        $t('designer.use110000RowsForVertical'),
        region.id,
      );
}

export const paperPresets = [
  { value: 'A3', name: 'A3', group: 'standardPaper', width: 297, height: 420 },
  { value: 'A4', name: 'A4', group: 'standardPaper', width: 210, height: 297 },
  { value: 'A5', name: 'A5', group: 'standardPaper', width: 148, height: 210 },
  { value: 'A6', name: 'A6', group: 'standardPaper', width: 105, height: 148 },
  {
    value: 'B5_ISO',
    name: 'B5（ISO）',
    group: 'standardPaper',
    width: 176,
    height: 250,
  },
  {
    value: 'B5_JIS',
    name: 'B5（JIS）',
    group: 'standardPaper',
    width: 182,
    height: 257,
  },
  {
    value: 'Letter',
    name: 'Letter',
    group: 'standardPaper',
    width: 215.9,
    height: 279.4,
  },
  {
    value: 'Legal',
    name: 'Legal',
    group: 'standardPaper',
    width: 215.9,
    height: 355.6,
  },
  ...(
    [
      [73, 130],
      [76, 130],
      [100, 113],
      [100, 150],
      [100, 180],
      [100, 210],
    ] as const
  ).map(([width, height]) => ({
    value: `WAYBILL_${width}_${height}`,
    name: '',
    group: 'shippingLabels',
    width,
    height,
  })),
  ...(
    [
      [80, 50],
      [100, 70],
      [100, 100],
      [101.6, 152.4],
    ] as const
  ).map(([width, height]) => ({
    value: `LABEL_${width}_${height}`,
    get name() {
      return width === 101.6 ? $t('designer.size4x6') : '';
    },
    group: 'labelSizes',
    width,
    height,
  })),
];

export function paperOptions() {
  return [
    ...['standardPaper', 'shippingLabels', 'labelSizes'].map((group) => ({
      label: $t(`designer.${group}`),
      options: paperPresets
        .filter((p) => p.group === group)
        .map((p) => ({
          value: p.value,
          label: `${p.name ? `${p.name} · ` : ''}${p.width}×${p.height} mm`,
        })),
    })),
    {
      label: $t('designer.custom'),
      options: [{ value: '自定义', label: $t('designer.customSizeMm') }],
    },
  ];
}

export function paperPreset(print: PrintSettings) {
  return paperPresets.find(
    (p) =>
      p.value === print.paper &&
      ((p.width === print.width && p.height === print.height) ||
        (p.width === print.height && p.height === print.width)),
  );
}

export function paperTitle(print: PrintSettings) {
  const name = paperPreset(print)?.name;
  return `${name ? `${name} · ` : ''}${print.width}×${print.height} mm`;
}

/** 设计态参考范围只使用手动打印比例，自动适配后的分页以预览为准。 */
export function paperReference(print: PrintSettings) {
  const width =
    (print.width - print.marginLeft - print.marginRight) / print.scale;
  const height =
    (print.height - print.marginTop - print.marginBottom) / print.scale;
  return print.scale > 0 &&
    Number.isFinite(width) &&
    Number.isFinite(height) &&
    width > 0 &&
    height > 0
    ? { width, height }
    : undefined;
}
