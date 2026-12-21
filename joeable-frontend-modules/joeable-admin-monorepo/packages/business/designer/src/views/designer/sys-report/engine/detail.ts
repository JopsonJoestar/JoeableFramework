import type {
  Merge,
  ReportCell,
  ReportDefinition,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';
import type { BatchRequest } from './batch';

import { $t } from '@joeable/core/locales';

import { rangeCells, referencedCellIds } from './commands';
import { address, contains, rangeAddress } from './grid';
import { requiredValue } from './required-value';

export function checkDetailLayers(sheet: ReportSheet, range: Merge) {
  if (sheet.layers.length === 0) return;
  const x = [0];
  const y = [0];
  for (let i = 0; i < sheet.columnCount; i++)
    x.push(requiredValue(x[i]) + (sheet.columnWidths[i] ?? 22));
  for (let i = 0; i < sheet.rowCount; i++)
    y.push(requiredValue(y[i]) + (sheet.rowHeights[i] ?? 7));
  for (const l of sheet.layers) {
    const left = requiredValue(x[l.anchorColumn]) + l.offsetX;
    const top = requiredValue(y[l.anchorRow]) + l.offsetY;
    if (
      contains(range, l.anchorRow, l.anchorColumn) ||
      (left < requiredValue(x[range.endColumn + 1]) &&
        left + l.width > requiredValue(x[range.startColumn]) &&
        top < requiredValue(y[range.endRow + 1]) &&
        top + l.height > requiredValue(y[range.startRow]))
    )
      throw new Error(
        $t('designer.layerOverlap', [address(l.anchorRow, l.anchorColumn)]),
      );
  }
}

export function inspectDetail(
  definition: ReportDefinition,
  sheet: ReportSheet,
  id: string,
) {
  const region = sheet.regions.find((r) => r.id === id);
  if (
    !region ||
    region.type !== 'DETAIL' ||
    region.direction !== 'ROWS' ||
    region.endRow !== region.startRow ||
    region.parentId ||
    region.relationId ||
    region.headerRows ||
    region.footerRows ||
    sheet.regions.some((r) => r.parentId === id)
  )
    throw new Error($t('designer.onlyStandaloneVerticalDetailsWithASingle'));
  const dataset = definition.datasets.find(
    (d) => d.sysReportDatasetId === region.datasetId,
  );
  if (!dataset) throw new Error($t('designer.theDetailDatasetWasRemoved'));
  const row = region.startRow;
  const index = new Map(
    rangeCells(sheet, { ...region, startRow: Math.max(0, row - 1) }).map(
      (c) => [address(c.row, c.column), c],
    ),
  );
  const columns = new Map<string, { data: ReportCell; title?: ReportCell }>();
  let headers = true;
  for (let i = region.startColumn; i <= region.endColumn; i++) {
    const pos = address(row, i);
    const data = index.get(pos);
    const title = row > 0 ? index.get(address(row - 1, i)) : undefined;
    const serial =
      i === region.startColumn &&
      data?.expression === 'ROWNO()' &&
      !data.binding;
    const key = serial ? '' : data?.binding?.fieldId;
    if (
      !data ||
      key === undefined ||
      columns.has(key) ||
      (!serial &&
        (data.expression ||
          data.binding?.datasetId !== region.datasetId ||
          !dataset.fields.some((f) => f.sysReportDatasetFieldId === key))) ||
      data.dynamicMerge ||
      data.diagonal
    )
      throw new Error($t('designer.manualDetailChange', [pos]));
    if (
      !title ||
      typeof title.value !== 'string' ||
      !title.value.trim() ||
      title.expression ||
      title.binding ||
      title.diagonal ||
      title.dynamicMerge ||
      !title.style.bold ||
      title.style.align !== 'center'
    )
      headers = false;
    columns.set(key, { data, title });
  }
  if (!headers) {
    // 标题不完整时无法区分自定义表头和独立内容，不能仅把绑定挪走。
    const ambiguous = [...columns.values()].find(
      ({ title }) =>
        title &&
        (title.binding ||
          title.expression ||
          title.diagonal ||
          String(title.value ?? '').trim()),
    );
    if (ambiguous?.title) {
      throw new Error(
        $t('designer.uncertainHeader', [
          address(ambiguous.title.row, ambiguous.title.column),
        ]),
      );
    }
    for (const item of columns.values()) delete item.title;
  }
  const range = { ...region, startRow: row - Number(headers) };
  for (const item of [...sheet.merges, ...sheet.regions]) {
    if ('id' in item && item.id === id) continue;
    if (
      item.startColumn <= range.endColumn &&
      item.endColumn >= range.startColumn &&
      item.startRow <= range.endRow &&
      item.endRow >= range.startRow
    )
      throw new Error($t('designer.regionConflict', [rangeAddress(item)]));
  }
  const covered = rangeCells(sheet, range);
  const used = referencedCellIds(
    definition,
    covered.map((c) => c.id),
  );
  const conflicts = covered
    .filter(
      (c) =>
        used.has(c.id) ||
        c.conditions.length > 0 ||
        c.hiddenExpression ||
        c.hidden,
    )
    .map((c) => address(c.row, c.column));
  if (
    definition.links.some((l) => l.sourceKey === id) ||
    sheet.cells.some((c) => c.dynamicMerge?.regionId === id)
  )
    conflicts.push(rangeAddress(region));
  if (conflicts.length > 0)
    throw new Error($t('designer.checkReferences', [conflicts.join('、')]));
  checkDetailLayers(sheet, range);
  const request: BatchRequest = {
    start: address(range.startRow, region.startColumn),
    regionId: id,
    sheetId: sheet.sysReportSheetId,
    datasetId: dataset.sysReportDatasetId,
    detail: true,
    headers,
    serial: columns.has(''),
    border: false,
    autoWidth: false,
    fields: [...columns]
      .filter(([key]) => !!key)
      .map(([key, c]) => ({
        id: key,
        width: sheet.columnWidths[c.data.column] ?? 22,
        title: c.title ? String(c.title.value) : undefined,
      })),
  };
  return { request, columns, range, region, dataset };
}

export function editableDetail(
  definition: ReportDefinition,
  sheet: ReportSheet,
  id: string,
) {
  const edit = inspectDetail(definition, sheet, id);
  const { range, request } = edit;
  if (request.fields.length === 0)
    throw new Error($t('designer.bindFieldsToThisRegionFirst'));
  for (let col = range.startColumn; col <= range.endColumn; col++)
    if (sheet.hiddenColumns?.[col])
      throw new Error(
        $t('designer.unhideColumn', [address(0, col).slice(0, -1)]),
      );
  for (let row = range.startRow; row <= range.endRow; row++)
    if (sheet.hiddenRows?.[row] || sheet.rowHiddenExpressions?.[row])
      throw new Error($t('designer.checkHiddenRow', [row + 1]));
  return edit;
}
export function widthImpact(
  s: ReportSheet,
  range: Merge,
  first: number,
  last: number,
) {
  const result = new Set<string>();
  for (const c of s.cells)
    if (
      c.column >= first &&
      c.column <= last &&
      !contains(range, c.row, c.column)
    )
      result.add(address(c.row, c.column));
  for (const r of [...s.regions, ...s.merges])
    if (
      r.endColumn >= first &&
      r.startColumn <= last &&
      (r.startRow < range.startRow || r.endRow > range.endRow)
    )
      result.add(rangeAddress(r));
  for (const l of s.layers)
    result.add($t('designer.layerAt', [address(l.anchorRow, l.anchorColumn)]));
  if (s.print.backgroundFileId) result.add($t('designer.printOverlay'));
  return [...result];
}
