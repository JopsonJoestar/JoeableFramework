import type {
  BorderLine,
  BorderSide,
  CellStyle,
  Merge,
  ReportDefinition,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';

import { $t } from '@joeable/core/locales';

import { formatText } from './formats';
import {
  cellText,
  contains,
  sameRange,
  selectedCell,
  shiftReportObjects,
} from './grid';
import { autoFitSizes } from './layout';
import { clone, defaultStyle } from './model';
import { validatePrintSettings } from './paper';
import { borders, borderSides } from './style';

export type BorderPreset = 'all' | 'inside' | 'none' | 'outside' | BorderSide;
export type GwSheetCommand =
  | { type: 'auto-column-width' | 'auto-row-height' }
  | { type: 'binding'; datasetId: string; fieldId: string }
  | { type: 'border'; preset: BorderPreset; line: BorderLine }
  | { type: 'clear-content' | 'clear-format' | 'unmerge' }
  | { type: 'column-width' | 'row-height'; value: number }
  | { type: 'content'; value: string }
  | { type: 'delete-column' | 'delete-row' }
  | { type: 'expression'; value: string }
  | { type: 'insert-column' | 'insert-row'; count?: number }
  | { type: 'merge'; discard?: boolean }
  | { type: 'style'; patch: Partial<CellStyle> };
export type PasteMode = 'all' | 'format' | 'text';
export interface SheetClipboard {
  sheetId: string;
  range: Merge;
  cells: ReportSheet['cells'];
  merges: Merge[];
  text: string;
  cut: boolean;
}
export function rangeCells(sheet: ReportSheet, range: Merge) {
  return sheet.cells.filter((c) => contains(range, c.row, c.column));
}
export function assertCapacity(sheet: ReportSheet) {
  if (sheet.rowCount < 1 || sheet.columnCount < 1)
    throw new Error($t('designer.keepAtLeastOneRowAndOne'));
  if (
    sheet.rowCount > 10_000 ||
    sheet.columnCount > 200 ||
    sheet.cells.length > 20_000
  )
    throw new Error($t('designer.thisExceedsTheTemplateLimitOf10'));
}
export function assertReportCapacity(
  definition: ReportDefinition,
  changed: ReportSheet[],
) {
  const updates = new Map(changed.map((s) => [s.sysReportSheetId, s]));
  if (
    definition.sheets.reduce(
      (total, s) => total + (updates.get(s.sysReportSheetId) ?? s).cells.length,
      0,
    ) > 20_000
  )
    throw new Error($t('designer.theTemplateExceeds20000Cells'));
}
// 单元格 ID 遵循 ReportDefinitionValidator 的 32 位十六进制约束。
// 排除同一批移动或删除的单元格之间的引用，保留所有外部依赖。
export function referencedCellIds(definition: ReportDefinition, ids: string[]) {
  const candidates = new Set(ids);
  const used = new Set<string>();
  if (candidates.size === 0) return used;
  const scan = (expression?: null | string) => {
    if (!expression) return;
    for (const [id] of expression.matchAll(/[0-9a-f]{32}/g))
      if (candidates.has(id)) used.add(id);
  };
  for (const link of definition.links) {
    if (link.sourceKey && candidates.has(link.sourceKey))
      used.add(link.sourceKey);
    for (const expr of Object.values(link.config.parameterMappings ?? {}))
      scan(expr);
  }
  for (const sheet of definition.sheets) {
    for (const cell of sheet.cells) {
      if (candidates.has(cell.id)) continue;
      scan(cell.expression);
      scan(cell.hiddenExpression);
      for (const condition of cell.conditions) scan(condition.expression);
    }
    for (const layer of sheet.layers) scan(layer.expression);
    for (const expr of Object.values(sheet.rowHiddenExpressions ?? {}))
      scan(expr);
  }
  return used;
}
export function assertUnreferenced(
  definition: ReportDefinition,
  ids: string[],
) {
  if (referencedCellIds(definition, ids).size > 0)
    throw new Error($t('designer.removeExpressionOrLinkReferencesToThe'));
}
export function validateSheetName(
  name: string,
  sheets: ReportSheet[],
  id?: string,
) {
  if (!name.trim() || name.length > 31 || /[[\]:*?/\\]/.test(name))
    throw new Error($t('designer.sheetNameRules'));
  if (
    sheets.some(
      (s) =>
        s.sysReportSheetId !== id &&
        s.sheetName.toLocaleLowerCase() === name.toLocaleLowerCase(),
    )
  )
    throw new Error($t('designer.sheetNamesMustBeUnique'));
}
export function nextSheetName(base: string, sheets: ReportSheet[]) {
  base = base.replaceAll(/[\]:*?/\\[]/g, ' ').trim() || 'Sheet';
  let n = 2;
  let name = base.slice(0, 31);
  while (
    sheets.some(
      (s) => s.sheetName.toLocaleLowerCase() === name.toLocaleLowerCase(),
    )
  ) {
    const suffix = ` (${n++})`;
    name = base.slice(0, 31 - suffix.length) + suffix;
  }
  return name;
}
function each(range: Merge, action: (row: number, column: number) => void) {
  for (let r = range.startRow; r <= range.endRow; r++)
    for (let c = range.startColumn; c <= range.endColumn; c++) action(r, c);
}
function intersects(a: Merge, b: Merge) {
  return (
    a.startRow <= b.endRow &&
    a.endRow >= b.startRow &&
    a.startColumn <= b.endColumn &&
    a.endColumn >= b.startColumn
  );
}
function encloses(a: Merge, b: Merge) {
  return (
    contains(a, b.startRow, b.startColumn) && contains(a, b.endRow, b.endColumn)
  );
}
export function executeSheetCommand(
  original: ReportSheet,
  range: Merge,
  command: GwSheetCommand,
  definition: ReportDefinition,
): ReportSheet {
  const local =
    command.type === 'content' ||
    command.type === 'binding' ||
    command.type === 'expression' ||
    command.type === 'style' ||
    command.type === 'clear-content' ||
    command.type === 'clear-format';
  const sheet = local
    ? {
        ...original,
        cells: original.cells.map((cell) =>
          contains(range, cell.row, cell.column) ? clone(cell) : cell,
        ),
      }
    : clone(original);
  if (
    (command.type === 'content' ||
      command.type === 'expression' ||
      command.type === 'binding') &&
    rangeCells(sheet, range).some((c) => c.diagonal)
  )
    throw new Error($t('designer.turnOffTheDiagonalHeaderOrEdit'));
  if (
    command.type.startsWith('insert-') ||
    command.type.startsWith('delete-')
  ) {
    const axis = command.type.endsWith('row') ? 'row' : 'column';
    const start = axis === 'row' ? range.startRow : range.startColumn;
    const end = axis === 'row' ? range.endRow : range.endColumn;
    const inserting = command.type.startsWith('insert-');
    const count =
      'count' in command && command.count !== undefined
        ? command.count
        : end - start + 1;
    if (!Number.isInteger(count) || count < 1)
      throw new Error($t('designer.insertAPositiveWholeNumber'));
    const delta = inserting ? count : -(end - start + 1);
    const total = (axis === 'row' ? sheet.rowCount : sheet.columnCount) + delta;
    if (total < 1 || total > (axis === 'row' ? 10_000 : 200))
      throw new Error($t('designer.rowOrColumnCountExceedsTemplateCapacity'));
    if (!inserting)
      assertUnreferenced(
        definition,
        sheet.cells
          .filter((c) => c[axis] >= start && c[axis] <= end)
          .map((c) => c.id),
      );
    shiftReportObjects(sheet, axis, start, delta);
    const move = (value: number) => {
      if (inserting) return value >= start ? value + delta : value;
      if (value > end) return value + delta;
      return value >= start ? start : value;
    };
    sheet.cells = sheet.cells
      .filter((c) => inserting || c[axis] < start || c[axis] > end)
      .map((c) => ({ ...c, [axis]: move(c[axis]) }));
    const a = axis === 'row' ? 'startRow' : 'startColumn';
    const b = axis === 'row' ? 'endRow' : 'endColumn';
    sheet.merges = sheet.merges
      .filter((m) => inserting || m[a] < start || m[b] > end)
      .map((m) => ({
        ...m,
        [a]: move(m[a]),
        [b]: Math.min(
          total - 1,
          !inserting && m[b] >= start && m[b] <= end ? start - 1 : move(m[b]),
        ),
      }))
      .filter(
        (m) =>
          m.startRow <= m.endRow &&
          m.startColumn <= m.endColumn &&
          (m.startRow !== m.endRow || m.startColumn !== m.endColumn),
      );
    const sizes = axis === 'row' ? 'rowHeights' : 'columnWidths';
    sheet[sizes] = Object.fromEntries(
      Object.entries(sheet[sizes])
        .filter(([i]) => inserting || Number(i) < start || Number(i) > end)
        .map(([i, v]) => [move(Number(i)), v]),
    );
    if (axis === 'row') sheet.rowCount = total;
    else sheet.columnCount = total;
  } else if (command.type === 'merge') {
    if (
      range.startRow === range.endRow &&
      range.startColumn === range.endColumn
    )
      return sheet;
    if (sheet.merges.some((m) => intersects(m, range) && !encloses(range, m)))
      throw new Error($t('designer.includeEntireMergedCellsInTheSelection'));
    const removed = rangeCells(sheet, range).filter(
      (c) => c.row !== range.startRow || c.column !== range.startColumn,
    );
    assertUnreferenced(
      definition,
      removed.map((c) => c.id),
    );
    if (
      !command.discard &&
      removed.some(
        (c) =>
          c.binding ||
          c.expression ||
          (c.value !== '' && c.value !== null && c.value !== undefined),
      )
    )
      throw new Error($t('designer.mergingKeepsTheTopLeftValueOnly'));
    for (const cell of removed) {
      cell.value = '';
      cell.binding = null;
      cell.expression = null;
      cell.conditions = [];
    }
    sheet.merges = sheet.merges.filter((m) => !intersects(m, range));
    sheet.merges.push(clone(range));
    selectedCell(sheet, range.startRow, range.startColumn);
  } else if (command.type === 'unmerge') {
    sheet.merges = sheet.merges.filter((m) => !intersects(m, range));
  } else if (
    command.type === 'auto-column-width' ||
    command.type === 'auto-row-height'
  ) {
    const row = command.type === 'auto-row-height';
    Object.assign(
      row ? sheet.rowHeights : sheet.columnWidths,
      autoFitSizes(
        sheet,
        range,
        row,
        undefined,
        Object.fromEntries(
          definition.datasets.flatMap((d) =>
            d.fields.map((f) => [f.sysReportDatasetFieldId, f.fieldName]),
          ),
        ),
      ),
    );
  } else if (command.type === 'row-height' || command.type === 'column-width') {
    const row = command.type === 'row-height';
    if (
      !Number.isFinite(command.value) ||
      command.value < 2 ||
      command.value > 500
    )
      throw new Error($t('designer.useRowHeightsAndColumnWidthsFrom'));
    for (
      let i = row ? range.startRow : range.startColumn;
      i <= (row ? range.endRow : range.endColumn);
      i++
    )
      (row ? sheet.rowHeights : sheet.columnWidths)[i] = command.value;
  } else {
    if (
      (range.endRow - range.startRow + 1) *
        (range.endColumn - range.startColumn + 1) >
      20_000
    )
      throw new Error($t('designer.selectionExceeds20000Cells'));
    const cellIndex = new Map(
      sheet.cells.map((c) => [`${c.row}:${c.column}`, c]),
    );
    const changedEdges: Array<{
      range: Merge;
      side: BorderSide;
      line?: BorderLine;
    }> = [];
    each(range, (r, c) => {
      if (
        (command.type === 'content' ||
          command.type === 'expression' ||
          command.type === 'binding') &&
        (r !== range.startRow || c !== range.startColumn)
      )
        return;
      const merge = sheet.merges.find((m) => contains(m, r, c));
      if (
        (command.type === 'clear-content' || command.type === 'clear-format') &&
        !cellIndex.has(`${r}:${c}`)
      )
        return;
      if (
        command.type === 'border' &&
        merge &&
        (merge.startRow !== r || merge.startColumn !== c)
      )
        return;
      const cell = selectedCell(sheet, r, c, cellIndex);
      if (command.type === 'style')
        cell.style = { ...cell.style, ...clone(command.patch) };
      else if (command.type === 'clear-format') cell.style = defaultStyle();
      else if (command.type === 'expression') {
        cell.value = '';
        cell.expression = command.value || null;
        cell.binding = null;
      } else if (command.type === 'binding') {
        cell.binding = {
          datasetId: command.datasetId,
          fieldId: command.fieldId,
        };
        cell.expression = null;
        cell.value = '';
      } else if (
        command.type === 'content' ||
        command.type === 'clear-content'
      ) {
        cell.value = command.type === 'content' ? command.value : '';
        if (command.type === 'clear-content' && cell.diagonal) {
          cell.diagonal.first = '';
          cell.diagonal.second = '';
        }
        cell.binding = null;
        cell.expression = null;
      } else if (command.type === 'border') {
        const edges =
          command.preset === 'none' ? {} : clone(borders(cell.style));
        for (const side of borderSides) {
          const outside = {
            top: r === range.startRow,
            bottom: (merge?.endRow ?? r) === range.endRow,
            left: c === range.startColumn,
            right: (merge?.endColumn ?? c) === range.endColumn,
          }[side];
          if (
            command.preset === 'all' ||
            (command.preset === 'outside' && outside) ||
            (command.preset === 'inside' && !outside) ||
            (command.preset === side && outside)
          ) {
            edges[side] = clone(command.line);
            changedEdges.push({
              range: merge ?? {
                startRow: r,
                endRow: r,
                startColumn: c,
                endColumn: c,
              },
              side,
              line: command.line,
            });
          } else if (command.preset === 'none')
            changedEdges.push({
              range: merge ?? {
                startRow: r,
                endRow: r,
                startColumn: c,
                endColumn: c,
              },
              side,
            });
        }
        cell.style.borders = edges;
        cell.style.border = Object.keys(edges).length > 0;
      }
    });
    for (const change of changedEdges) {
      const r = change.range;
      const side = change.side;
      const vertical = side === 'left' || side === 'right';
      const end = vertical ? r.endRow : r.endColumn;
      const start = vertical ? r.startRow : r.startColumn;
      const opposite: BorderSide = (
        { left: 'right', right: 'left', top: 'bottom', bottom: 'top' } as const
      )[side];
      for (let index = start; index <= end; index++) {
        const [row = 0, column = 0] = {
          top: [r.startRow - 1, index],
          bottom: [r.endRow + 1, index],
          left: [index, r.startColumn - 1],
          right: [index, r.endColumn + 1],
        }[side];
        const merged = sheet.merges.find((m) => contains(m, row, column));
        const neighbor = cellIndex.get(
          `${merged?.startRow ?? row}:${merged?.startColumn ?? column}`,
        );
        if (!neighbor) continue;
        const edges = { ...borders(neighbor.style) };
        if (change.line) edges[opposite] = clone(change.line);
        else {
          const keep = Object.fromEntries(
            Object.entries(edges).filter(([key]) => key !== opposite),
          );
          neighbor.style.borders = keep;
          neighbor.style.border = Object.keys(keep).length > 0;
          continue;
        }
        neighbor.style.borders = edges;
        neighbor.style.border = Object.keys(edges).length > 0;
      }
    }
  }
  for (const cell of sheet.cells)
    if (cell.style.format === 'CNY_UPPER' && !cell.binding && !cell.expression)
      formatText(String(cell.value ?? ''), 'CNY_UPPER');
  assertCapacity(sheet);
  validatePrintSettings(sheet);
  return sheet;
}
export function captureClipboard(
  sheet: ReportSheet,
  range: Merge,
  cut: boolean,
  labels: Record<string, string> = {},
): SheetClipboard {
  if (
    (range.endRow - range.startRow + 1) *
      (range.endColumn - range.startColumn + 1) >
    20_000
  )
    throw new Error($t('designer.copiedRangeExceeds20000Cells'));
  if (sheet.merges.some((m) => intersects(m, range) && !encloses(range, m)))
    throw new Error($t('designer.copyCompleteMergedCells'));
  const rows: string[] = [];
  const index = new Map(sheet.cells.map((c) => [`${c.row}:${c.column}`, c]));
  for (let r = range.startRow; r <= range.endRow; r++) {
    const values: string[] = [];
    for (let c = range.startColumn; c <= range.endColumn; c++) {
      const cell = index.get(`${r}:${c}`);
      const text = cell ? cellText(cell, labels) : '';
      values.push(
        /[\t\r\n"]/.test(text) ? `"${text.replaceAll('"', '""')}"` : text,
      );
    }
    rows.push(values.join('\t'));
  }
  return {
    sheetId: sheet.sysReportSheetId,
    range: clone(range),
    cells: clone(rangeCells(sheet, range)),
    merges: clone(sheet.merges.filter((m) => encloses(range, m))),
    text: rows.join('\n'),
    cut,
  };
}
export function parseClipboardText(text: string): string[][] {
  let row: string[] = [];
  const rows: string[][] = [row];
  let count = 0;
  let quoted = false;
  let value = '';
  const push = () => {
    row.push(value);
    value = '';
    if (++count > 20_000 || rows.length > 10_000 || row.length > 200)
      throw new Error($t('designer.pastedTextExceedsTemplateCapacity'));
  };
  text = text.replaceAll('\r\n', '\n').replaceAll('\r', '\n');
  for (let i = 0; i < text.length; i++) {
    const ch = text.charAt(i);
    if (ch === '"' && (quoted || value === '')) {
      if (quoted && text[i + 1] === '"') {
        value += '"';
        i++;
      } else quoted = !quoted;
    } else if (!quoted && ch === '\t') push();
    else if (!quoted && ch === '\n') {
      push();
      row = [];
      rows.push(row);
    } else value += ch;
  }
  if (quoted) throw new Error($t('designer.unclosedQuotationMarkInPastedText'));
  if (
    rows.length > 1 &&
    text.endsWith('\n') &&
    row.length === 0 &&
    value === ''
  )
    rows.pop();
  else push();
  return rows;
}
export function pasteCells(
  original: ReportSheet,
  range: Merge,
  clipboard: SheetClipboard,
  mode: PasteMode,
  definition: ReportDefinition,
  labels: Record<string, string> = {},
): ReportSheet {
  const sheet = clone(original);
  const source = clipboard.range;
  const height = source.endRow - source.startRow + 1;
  const width = source.endColumn - source.startColumn + 1;
  const target: Merge = {
    ...range,
    endRow: range.startRow + height - 1,
    endColumn: range.startColumn + width - 1,
  };
  if (mode === 'format') {
    target.endRow = Math.max(target.endRow, range.endRow);
    target.endColumn = Math.max(target.endColumn, range.endColumn);
  }
  if (
    (target.endRow - target.startRow + 1) *
      (target.endColumn - target.startColumn + 1) >
    20_000
  )
    throw new Error($t('designer.pastedRangeExceeds20000Cells'));
  sheet.rowCount = Math.max(sheet.rowCount, target.endRow + 1);
  sheet.columnCount = Math.max(sheet.columnCount, target.endColumn + 1);
  assertCapacity(sheet);
  if (
    mode !== 'format' &&
    sheet.merges.some(
      (m) =>
        intersects(m, target) &&
        !encloses(target, m) &&
        !(
          height === 1 &&
          width === 1 &&
          m.startRow === target.startRow &&
          m.startColumn === target.startColumn
        ),
    )
  )
    throw new Error($t('designer.pasteEntireMergedCells'));
  if (clipboard.cut && mode !== 'all')
    throw new Error($t('designer.useFullPasteAfterCutting'));
  if (clipboard.cut) {
    const sourceSheet = definition.sheets.find(
      (s) => s.sysReportSheetId === clipboard.sheetId,
    );
    if (!sourceSheet) throw new Error($t('designer.theSourceSheetWasDeleted'));
    const current = rangeCells(sourceSheet, source);
    const merges = sourceSheet.merges.filter((m) => intersects(source, m));
    const captured = new Map(
      clipboard.merges.map((m) => [`${m.startRow}:${m.startColumn}`, m]),
    );
    if (
      merges.length !== captured.size ||
      merges.some((m) => {
        const old = captured.get(`${m.startRow}:${m.startColumn}`);
        return !old || !sameRange(m, old);
      }) ||
      JSON.stringify(current) !== JSON.stringify(clipboard.cells)
    )
      throw new Error($t('designer.theSourceChangedCutAgain'));
    if (clipboard.sheetId !== original.sysReportSheetId) {
      assertUnreferenced(
        definition,
        current.map((c) => c.id),
      );
      const ids = new Set(current.map((c) => c.id));
      if (
        current.some((c) =>
          [
            c.expression,
            c.hiddenExpression,
            ...c.conditions.map((v) => v.expression),
          ].some((expression) =>
            [
              ...(expression ?? '').matchAll(
                /cells\[['"]([0-9a-f]{32})['"]\]/g,
              ),
            ].some((m) => m[1] !== undefined && !ids.has(m[1])),
          ),
        )
      )
        throw new Error(
          $t('designer.movingBetweenSheetsCannotPreserveReferencesTo'),
        );
    }
    const removed = rangeCells(original, target).filter(
      (c) =>
        clipboard.sheetId !== original.sysReportSheetId ||
        !contains(source, c.row, c.column),
    );
    assertUnreferenced(
      definition,
      removed.map((c) => c.id),
    );
    if (clipboard.sheetId === original.sysReportSheetId) {
      sheet.cells = sheet.cells.filter(
        (c) => !contains(source, c.row, c.column),
      );
      sheet.merges = sheet.merges.filter((m) => !encloses(source, m));
    }
  }
  const mapping = new Map<string, string>();
  const sourceIndex = new Map(
    clipboard.cells.map((c) => [`${c.row}:${c.column}`, c]),
  );
  const targetIndex = new Map(
    sheet.cells.map((c) => [`${c.row}:${c.column}`, c]),
  );
  const copied: ReportSheet['cells'] = [];
  each(target, (r, c) => {
    const sc = source.startColumn + ((c - target.startColumn) % width);
    const sr = source.startRow + ((r - target.startRow) % height);
    const from = sourceIndex.get(`${sr}:${sc}`);
    const cell = selectedCell(sheet, r, c, targetIndex);
    if (mode === 'format') {
      cell.style = from ? clone(from.style) : defaultStyle();
      return;
    }
    if (mode === 'text') {
      if (cell.diagonal)
        throw new Error($t('designer.turnOffTheDiagonalHeaderBeforePasting'));
      cell.value = from ? cellText(from, labels) : '';
      cell.binding = null;
      cell.expression = null;
      return;
    }
    const id = clipboard.cut && from ? from.id : cell.id;
    const next = from
      ? { ...clone(from), id, row: r, column: c }
      : {
          ...cell,
          diagonal: null,
          dynamicMerge: null,
          hidden: false,
          hiddenExpression: null,
          value: '',
          expression: null,
          binding: null,
          style: defaultStyle(),
          conditions: [],
        };
    if (from) mapping.set(from.id, next.id);
    Object.assign(
      cell,
      {
        binding: null,
        expression: null,
        diagonal: null,
        dynamicMerge: null,
        hidden: false,
        hiddenExpression: null,
      },
      next,
    );
    copied.push(cell);
  });
  if (mode === 'all') {
    if (!clipboard.cut)
      for (const cell of copied) {
        const rewrite = (expression: string) =>
          expression.replaceAll(
            /cells\[['"]([0-9a-f]{32})['"]\]/g,
            (match, id: string) =>
              mapping.has(id) ? `cells['${mapping.get(id)}']` : match,
          );
        if (cell.expression) cell.expression = rewrite(cell.expression);
        if (cell.hiddenExpression)
          cell.hiddenExpression = rewrite(cell.hiddenExpression);
        for (const condition of cell.conditions)
          condition.expression = rewrite(condition.expression);
      }
    sheet.merges = sheet.merges.filter((m) => !encloses(target, m));
    sheet.merges.push(
      ...clipboard.merges.map((m) => ({
        startRow: target.startRow + m.startRow - source.startRow,
        endRow: target.startRow + m.endRow - source.startRow,
        startColumn: target.startColumn + m.startColumn - source.startColumn,
        endColumn: target.startColumn + m.endColumn - source.startColumn,
      })),
    );
  }
  for (const cell of copied)
    if (cell.dynamicMerge) {
      const region = sheet.regions.find(
        (r) => r.id === cell.dynamicMerge?.regionId,
      );
      if (
        !region ||
        region.startRow !== cell.row ||
        (cell.column >= region.startColumn &&
          cell.column <= region.endColumn) !==
          (cell.dynamicMerge.mode === 'EQUAL')
      )
        throw new Error($t('designer.removeTheDynamicMergeOrCopyThe'));
    }
  for (const cell of sheet.cells)
    if (cell.style.format === 'CNY_UPPER' && !cell.binding && !cell.expression)
      formatText(String(cell.value ?? ''), 'CNY_UPPER');
  assertCapacity(sheet);
  validatePrintSettings(sheet);
  return sheet;
}
