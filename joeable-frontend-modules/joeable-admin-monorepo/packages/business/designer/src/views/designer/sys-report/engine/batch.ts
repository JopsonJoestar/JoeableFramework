import type {
  Merge,
  ReportDefinition,
  ReportField,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';

import { $t } from '@joeable/core/locales';

import { batchPrint } from './batch-layout';
import {
  assertCapacity,
  assertReportCapacity,
  rangeCells,
  referencedCellIds,
} from './commands';
import { checkDetailLayers, inspectDetail } from './detail';
import {
  address,
  contains,
  parseAddress,
  rangeAddress,
  selectedCell,
} from './grid';
import { clone, newId } from './model';
import { validatePrintSettings } from './paper';
import { referenceIndex } from './references';

export interface BatchRequest {
  datasetId: string;
  sheetId: string;
  start: string;
  fields: { id: string; width: null | number; title?: string }[];
  rotate?: boolean;
  regionId?: string;
  align?: 'center' | 'left' | 'right';
  numericFormat?: string;
  headers: boolean;
  detail: boolean;
  autoWidth: boolean;
  border: boolean;
  serial: boolean;
}
export function fieldWidth(field: ReportField) {
  const characters = (field.fieldName.match(/./gsu) ?? []).reduce(
    (n, c) => n + ((c.codePointAt(0) ?? 0) > 255 ? 2 : 1),
    0,
  );
  const base = (() => {
    if (field.dataType === 'STRING') {
      return 32;
    }
    if (field.dataType === 'DATETIME') {
      return 38;
    }
    return 22;
  })();
  return Math.max(base, Math.min(60, characters * 2 + 5));
}
export function batchRange(request: BatchRequest): Merge {
  const [startRow, startColumn] = parseAddress(
    request.start.trim().toUpperCase(),
  );
  if (request.fields.length === 0)
    throw new Error($t('designer.selectAtLeastOneField'));
  const endRow = startRow + Number(request.headers);
  const endColumn =
    startColumn + request.fields.length + Number(request.serial) - 1;
  if (endRow >= 10_000 || endColumn >= 200)
    throw new Error($t('designer.theTargetExceeds10000RowsOr'));
  return { startRow, startColumn, endRow, endColumn };
}
function overlaps(a: Merge, b: Merge) {
  return (
    a.startRow <= b.endRow &&
    b.startRow <= a.endRow &&
    a.startColumn <= b.endColumn &&
    b.startColumn <= a.endColumn
  );
}
function checkTarget(
  definition: ReportDefinition,
  sheet: ReportSheet,
  range: Merge,
  detail: boolean,
) {
  const conflicts: string[] = [];
  for (const m of sheet.merges)
    if (overlaps(range, m))
      conflicts.push($t('designer.mergeAt', [rangeAddress(m)]));
  for (const r of sheet.regions)
    if (
      overlaps(range, r) ||
      (detail &&
        !r.parentId &&
        (r.direction !== 'ROWS' ||
          (r.startRow <= range.endRow && r.endRow >= range.endRow)))
    )
      conflicts.push($t('designer.dataAreaAt', [rangeAddress(r)]));
  for (const layer of sheet.layers)
    if (contains(range, layer.anchorRow, layer.anchorColumn))
      conflicts.push(
        $t('designer.layerAt', [address(layer.anchorRow, layer.anchorColumn)]),
      );
  const occupied = rangeCells(sheet, range);
  for (const cell of occupied) {
    if (
      cell.binding ||
      cell.expression ||
      cell.diagonal ||
      cell.dynamicMerge ||
      cell.hidden ||
      cell.hiddenExpression ||
      cell.conditions.length > 0 ||
      (cell.value !== '' && cell.value !== undefined)
    )
      conflicts.push(
        (cell.diagonal
          ? $t('designer.diagonalHeader')
          : $t('designer.existingContent')) + address(cell.row, cell.column),
      );
  }
  const used = referencedCellIds(
    definition,
    occupied.map((c) => c.id),
  );
  for (const cell of occupied)
    if (used.has(cell.id))
      conflicts.push(
        $t('designer.referenceAt', [address(cell.row, cell.column)]),
      );
  if (conflicts.length > 0)
    throw new Error($t('designer.startBlocked', [conflicts.join('、')]));
  if (detail && sheet.regions.length >= 100)
    throw new Error($t('designer.upTo100RegionsPerSheet'));
}
// 预检和构造都在原模板以外完成。成功后由编辑会话一次性替换工作表。
export function generateFields(
  definition: ReportDefinition,
  request: BatchRequest,
) {
  const dataset = definition.datasets.find(
    (ds) => ds.sysReportDatasetId === request.datasetId,
  );
  const sheet = definition.sheets.find(
    (s) => s.sysReportSheetId === request.sheetId,
  );
  if (!sheet || !dataset)
    throw new Error($t('designer.sheetOrDatasetChangedSelectAgain'));
  const fields = new Map(
    dataset.fields.map((f) => [f.sysReportDatasetFieldId, f]),
  );
  const range = batchRange(request);
  if (request.serial && !request.detail)
    throw new Error($t('designer.rowNumbersNeedARepeatingDetailRegion'));
  if (new Set(request.fields.map((f) => f.id)).size !== request.fields.length)
    throw new Error($t('designer.duplicateFieldsAreNotAllowed'));
  const edit = request.regionId
    ? inspectDetail(definition, sheet, request.regionId)
    : undefined;
  if (
    edit &&
    (!request.detail ||
      request.start !== edit.request.start ||
      request.datasetId !== edit.request.datasetId ||
      request.serial !== edit.request.serial ||
      request.headers !== edit.request.headers)
  )
    throw new Error($t('designer.theDetailPositionOrStructureChangedReopen'));
  if (edit) {
    const changed = edit.request.fields.filter(
      (f, i) => f.id !== request.fields[i]?.id,
    );
    if (changed.length > 0) {
      // 其他工作表独立绑定同一数据集字段不依赖本区域的位置，表达式和交互另行检查。
      const references = referenceIndex(definition, dataset, {
        includeDirectBindings: false,
      });
      const external = changed
        .flatMap((f) => references(f.id))
        .filter(
          (target) =>
            target.sheetId !== sheet.sysReportSheetId ||
            target.section !== 'cell' ||
            target.row === undefined ||
            target.column === undefined ||
            !contains(edit.range, target.row, target.column),
        );
      if (external.length > 0)
        throw new Error(
          $t('designer.fieldLinkedElsewhere', [
            [...new Set(external.map((t) => t.label))].join('、'),
          ]),
        );
    }
  }
  const source = edit
    ? {
        ...sheet,
        cells: sheet.cells.filter(
          (c) => !contains(edit.range, c.row, c.column),
        ),
        regions: sheet.regions.filter((r) => r.id !== request.regionId),
      }
    : sheet;
  checkTarget(definition, source, range, request.detail);
  if (edit) {
    const occupied = rangeCells(source, range);
    if (occupied.length > 0)
      throw new Error(
        $t('designer.occupiedExpansion', [
          occupied.map((c) => address(c.row, c.column)).join('、'),
        ]),
      );
  }
  const next: ReportSheet = {
    ...sheet,
    print: batchPrint(sheet, request),
    rowCount: Math.max(sheet.rowCount, range.endRow + 1),
    columnCount: Math.max(sheet.columnCount, range.endColumn + 1),
    columnWidths: { ...sheet.columnWidths },
    regions: [...sheet.regions],
    cells: source.cells.map((c) =>
      contains(range, c.row, c.column) ? clone(c) : c,
    ),
  };
  const index = new Map(next.cells.map((c) => [`${c.row}:${c.column}`, c]));
  function column(offset: number, width: null | number, field?: ReportField) {
    const col = range.startColumn + offset;
    const original = edit?.columns.get(field?.sysReportDatasetFieldId ?? '');
    const item = request.fields[offset - Number(request.serial)];
    const inherit =
      edit && !original
        ? (edit.columns.get(
            request.fields[offset - Number(request.serial) - 1]?.id ?? '',
          ) ??
          edit.columns.get(
            request.fields[offset - Number(request.serial) + 1]?.id ?? '',
          ))
        : undefined;
    function restore(
      cell: ReportSheet['cells'][number],
      old?: ReportSheet['cells'][number],
    ) {
      if (old) Object.assign(cell, clone(old), { column: col });
    }
    if (request.autoWidth) {
      if (width === null || !Number.isFinite(width) || width < 2 || width > 500)
        throw new Error($t('designer.useColumnWidthsFrom2To500'));
      next.columnWidths[col] = width;
    }
    if (request.headers) {
      const title = selectedCell(next, range.startRow, col, index);
      restore(title, original?.title);
      if (inherit?.title) title.style = clone(inherit.title.style);
      title.value = field
        ? item?.title?.trim() || field.fieldName
        : (original?.title?.value ?? $t('designer.rowNumber'));
      if (!original?.title)
        Object.assign(title.style, { bold: true, align: 'center' });
      if (request.border) {
        title.style.border = true;
        delete title.style.borders;
      }
    }
    const data = selectedCell(next, range.endRow, col, index);
    restore(data, original?.data);
    if (inherit) {
      data.style = clone(inherit.data.style);
      delete data.style.format;
    }
    if (request.align) data.style.align = request.align;
    if (
      request.numericFormat !== undefined &&
      field &&
      ['DECIMAL', 'INTEGER'].includes(field.dataType)
    )
      data.style.format = request.numericFormat;
    if (field)
      data.binding = {
        datasetId: request.datasetId,
        fieldId: field.sysReportDatasetFieldId,
      };
    else data.expression = 'ROWNO()';
    if (request.border) {
      data.style.border = true;
      delete data.style.borders;
    }
  }
  if (request.serial) column(0, 12);
  request.fields.forEach(({ id, width }, i) => {
    const f = fields.get(id);
    if (!f) throw new Error($t('designer.fieldsChangedSelectAgain'));
    column(i + Number(request.serial), width, f);
  });
  if (edit) {
    next.regions = next.regions.map((r) =>
      r.id === request.regionId ? { ...r, endColumn: range.endColumn } : r,
    );
    checkDetailLayers(next, range);
  } else if (request.detail)
    next.regions.push({
      ...range,
      startRow: range.endRow,
      id: newId(),
      type: 'DETAIL',
      datasetId: request.datasetId,
      direction: 'ROWS',
      headerRows: 0,
      footerRows: 0,
      groupFieldIds: [],
      aggregate: 'SUM',
    });
  if (edit || request.rotate || sheet.print.rangeMode === 'MANUAL')
    validatePrintSettings(next);
  assertCapacity(next);
  assertReportCapacity(definition, [next]);
  return { sheet: next, range };
}
