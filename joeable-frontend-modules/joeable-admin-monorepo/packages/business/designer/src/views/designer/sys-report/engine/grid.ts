import type {
  CellStyle,
  Merge,
  ReportCell,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';

import { $t } from '@joeable/core/locales';

import { fontStack, modelFont } from './fonts';
import { formatText } from './formats';
import { clone, defaultStyle, newId } from './model';
import { borders, borderSides } from './style';
export const PX_PER_MM = 96 / 25.4;
interface GridStyle {
  font?: { name?: string; size?: number; bold?: boolean; italic?: boolean };
  bgcolor?: string;
  color?: string;
  align?: CellStyle['align'];
  valign?: CellStyle['verticalAlign'];
  underline?: boolean;
  border?: Record<string, string[]>;
  textwrap?: boolean;
  strike?: boolean;
}
interface GridCell {
  text?: string;
  style?: number;
  merge?: [number, number];
  _report?: string;
}
export interface GridData {
  name: string;
  rows: {
    len: number;
    [index: number]: {
      height?: number;
      hide?: boolean;
      cells?: Record<number, GridCell>;
    };
  };
  cols: { len: number; [index: number]: { width?: number; hide?: boolean } };
  styles: GridStyle[];
  merges: string[];
}
export function address(row: number, col: number): string {
  let column = '';
  for (let n = col + 1; n > 0; n = Math.floor((n - 1) / 26))
    column = String.fromCodePoint(65 + ((n - 1) % 26)) + column;
  return column + (row + 1);
}
export function parseAddress(value: string): [number, number] {
  const match = /^([A-Z]+)([1-9]\d*)$/.exec(value);
  if (!match) throw new Error($t('designer.invalidAddress', [value]));
  let col = 0;
  for (const ch of match[1] ?? '')
    col = col * 26 + (ch.codePointAt(0) ?? 0) - 64;
  return [Number(match[2]) - 1, col - 1];
}
export function rangeAddress(range: Merge) {
  const first = address(range.startRow, range.startColumn);
  const last = address(range.endRow, range.endColumn);
  return first === last ? first : `${first}:${last}`;
}
export function sameRange(a: Merge, b: Merge) {
  return (
    a.startRow === b.startRow &&
    a.endRow === b.endRow &&
    a.startColumn === b.startColumn &&
    a.endColumn === b.endColumn
  );
}
export function singleCellRange(sheet: ReportSheet, r: Merge) {
  return (
    (r.startRow === r.endRow && r.startColumn === r.endColumn) ||
    sheet.merges.some((m) => sameRange(m, r))
  );
}
export function locateRange(sheet: ReportSheet, value: string): Merge {
  const parts = value
    .trim()
    .toUpperCase()
    .split(':')
    .map((s) => s.trim());
  if (parts.length > 2) throw new Error($t('designer.enterACellOrRangeSuchAs'));
  const [r, c] = parseAddress(parts[0] ?? '');
  const [y, x] = parseAddress(parts[1] ?? parts[0] ?? '');
  if (Math.max(r, y) >= sheet.rowCount || Math.max(c, x) >= sheet.columnCount)
    throw new Error(
      $t('designer.addressBounds', [
        address(sheet.rowCount - 1, sheet.columnCount - 1),
      ]),
    );
  if (r === y && c === x) {
    const merge = sheet.merges.find((m) => contains(m, r, c));
    if (merge) return { ...merge };
  }
  return {
    startRow: Math.min(r, y),
    endRow: Math.max(r, y),
    startColumn: Math.min(c, x),
    endColumn: Math.max(c, x),
  };
}
export function cellText(
  cell: ReportCell,
  labels: Record<string, string> = {},
) {
  if (cell.diagonal) return `${cell.diagonal.first} ╲ ${cell.diagonal.second}`;
  if (cell.expression) return `ƒ ${cell.expression}`;
  if (cell.binding) {
    const label =
      labels[cell.binding.fieldId] ??
      `${cell.binding.datasetId}.${cell.binding.fieldId}`;
    return `{{${label}}}`;
  }
  return String(cell.value ?? '');
}
export function fitLabel(
  text: string,
  space: number,
  measure: (value: string) => number,
) {
  const value = text.replaceAll(/[\r\n]+/g, ' ');
  if (measure(value) <= space) return value;
  if (measure('…') > space) return '';
  const chars = value.match(/./gsu) ?? [];
  let hi = chars.length;
  let lo = 0;
  while (lo < hi) {
    const mid = Math.ceil((lo + hi) / 2);
    if (measure(`${chars.slice(0, mid).join('')}…`) <= space) lo = mid;
    else hi = mid - 1;
  }
  return `${chars.slice(0, lo).join('')}…`;
}
export function displayCellText(
  cell: ReportCell,
  labels: Record<string, string> = {},
  showHidden = true,
) {
  const text =
    cell.binding && !cell.diagonal && !cell.expression
      ? (labels[cell.binding.fieldId] ??
        `${cell.binding.datasetId}.${cell.binding.fieldId}`)
      : cellText(cell, labels);
  const result =
    cell.binding || cell.expression || cell.diagonal
      ? text
      : formatText(text, cell.style.format);
  if (!cell.hidden) return result;
  return showHidden ? `◌ ${result}` : '';
}

export function toGrid(
  sheet: ReportSheet,
  labels: Record<string, string> = {},
  showHidden = true,
): GridData {
  const data: GridData = {
    name: sheet.sheetName,
    rows: { len: sheet.rowCount },
    cols: { len: sheet.columnCount },
    styles: [],
    merges: [],
  };
  for (const [r, h] of Object.entries(sheet.rowHeights))
    data.rows[Number(r)] = { height: h * PX_PER_MM };
  for (const [c, w] of Object.entries(sheet.columnWidths))
    data.cols[Number(c)] = { width: w * PX_PER_MM };
  if (!showHidden) {
    for (const [r, hidden] of Object.entries(sheet.hiddenRows ?? {}))
      if (hidden) (data.rows[Number(r)] ??= {}).hide = true;
    for (const [c, hidden] of Object.entries(sheet.hiddenColumns ?? {}))
      if (hidden) (data.cols[Number(c)] ??= {}).hide = true;
  }
  const indices = new Map<string, number>();
  for (const cell of sheet.cells) {
    const s = cell.style;
    const style: GridStyle = {
      font: {
        name: fontStack(s.fontFamily),
        size: s.fontSize,
        bold: s.bold,
        italic: s.italic,
      },
      bgcolor: s.background,
      color: s.color,
      align: s.align,
      valign: s.verticalAlign,
      underline: s.underline,
      textwrap: s.wrap !== false,
      strike: s.strike === true,
    };
    style.border = Object.fromEntries(
      Object.entries(borders(s)).map(([side, line]) => [
        side,
        [line.style, line.color],
      ]),
    );
    const key = JSON.stringify(style);
    let si = indices.get(key);
    if (si === undefined) {
      si = data.styles.push(style) - 1;
      indices.set(key, si);
    }
    const row = (data.rows[cell.row] ??= {});
    row.cells ??= {};
    row.cells[cell.column] = {
      text: displayCellText(cell, labels, showHidden),
      style: si,
      _report: cell.id,
    };
  }
  for (const merge of sheet.merges) {
    data.merges.push(
      `${address(merge.startRow, merge.startColumn)}:${address(
        merge.endRow,
        merge.endColumn,
      )}`,
    );
    const row = (data.rows[merge.startRow] ??= {});
    row.cells ??= {};
    const cell = (row.cells[merge.startColumn] ??= { text: '' });
    cell.merge = [
      merge.endRow - merge.startRow,
      merge.endColumn - merge.startColumn,
    ];
  }
  return data;
}
function object(value: unknown): Record<string, unknown> {
  return value !== null && typeof value === 'object' && !Array.isArray(value)
    ? (value as Record<string, unknown>)
    : {};
}
function millimeters(px: number, previous?: number) {
  const mm = px / PX_PER_MM;
  return previous !== undefined && Math.abs(mm - previous) < 1e-8
    ? previous
    : Number(mm.toFixed(6));
}
export function fromGrid(
  input: unknown,
  original: ReportSheet,
  labels: Record<string, string> = {},
  showHidden = true,
): ReportSheet {
  const data = object(Array.isArray(input) ? input[0] : input);
  const rows = object(data.rows);
  const cols = object(data.cols);
  const styles = Array.isArray(data.styles) ? data.styles : [];
  const sheet = clone(original);
  sheet.cells = [];
  sheet.merges = [];
  sheet.rowHeights = {};
  sheet.columnWidths = {};
  sheet.rowCount = Number(rows.len) || original.rowCount;
  sheet.columnCount = Number(cols.len) || original.columnCount;
  const previous = new Map(original.cells.map((c) => [c.id, c]));
  const used = new Set<string>();
  for (const [key, rv] of Object.entries(rows)) {
    const ri = Number(key);
    if (!Number.isInteger(ri)) continue;
    const row = object(rv);
    if (typeof row.height === 'number')
      sheet.rowHeights[ri] = millimeters(row.height, original.rowHeights[ri]);
    for (const [ck, cv] of Object.entries(object(row.cells))) {
      const ci = Number(ck);
      if (!Number.isInteger(ci)) continue;
      const raw = object(cv);
      const id = typeof raw._report === 'string' ? raw._report : '';
      const old = previous.get(id);
      const cell: ReportCell = old
        ? clone(old)
        : {
            id: newId(),
            row: ri,
            column: ci,
            value: '',
            style: defaultStyle(),
            conditions: [],
          };
      if (used.has(cell.id)) cell.id = newId();
      used.add(cell.id);
      cell.row = ri;
      cell.column = ci;
      const text =
        typeof raw.text === 'string' ||
        typeof raw.text === 'number' ||
        typeof raw.text === 'boolean'
          ? String(raw.text)
          : '';
      if (
        !old ||
        (text !== displayCellText(old, labels, showHidden) &&
          text !== cellText(old, labels))
      ) {
        if (old?.diagonal)
          throw new Error($t('designer.editBothDiagonalHeadingsInProperties'));
        cell.binding = null;
        cell.expression = text.startsWith('ƒ ') ? text.slice(2) : null;
        cell.value = cell.expression ? '' : text;
      }
      const gs = object(styles[Number(raw.style)]);
      const font = object(gs.font);
      const edges = Object.fromEntries(
        borderSides.flatMap((side) => {
          const edge = object(gs.border)[side];
          return Array.isArray(edge)
            ? [[side, { style: edge[0], color: edge[1] }]]
            : [];
        }),
      ) as NonNullable<CellStyle['borders']>;
      cell.style = {
        ...cell.style,
        fontFamily: modelFont(font.name),
        fontSize: Number(font.size) || 10.5,
        bold: font.bold === true,
        italic: font.italic === true,
        underline: gs.underline === true,
        color: typeof gs.color === 'string' ? gs.color : '#1f2937',
        background: typeof gs.bgcolor === 'string' ? gs.bgcolor : '#ffffff',
        align:
          gs.align === 'right' || gs.align === 'center' ? gs.align : 'left',
        verticalAlign:
          gs.valign === 'top' || gs.valign === 'bottom' ? gs.valign : 'middle',
        border: Object.keys(object(gs.border)).length > 0,
        ...((cell.style.borders !== null && cell.style.borders !== undefined) ||
        JSON.stringify(borders(cell.style)) !== JSON.stringify(edges)
          ? { borders: edges }
          : {}),
        ...(cell.style.wrap !== undefined || gs.textwrap === false
          ? { wrap: gs.textwrap !== false }
          : {}),
        ...(cell.style.strike !== undefined || gs.strike === true
          ? { strike: gs.strike === true }
          : {}),
      };
      sheet.cells.push(cell);
    }
  }
  // 保留已有单元格的稳定顺序，避免拖入新字段后仅因数组重排产生空撤销记录。
  const order = new Map(original.cells.map((cell, index) => [cell.id, index]));
  sheet.cells.sort(
    (a, b) =>
      (order.get(a.id) ?? original.cells.length) -
      (order.get(b.id) ?? original.cells.length),
  );
  for (const [key, cv] of Object.entries(cols)) {
    const ci = Number(key);
    const col = object(cv);
    if (Number.isInteger(ci) && typeof col.width === 'number')
      sheet.columnWidths[ci] = millimeters(
        col.width,
        original.columnWidths[ci],
      );
  }
  const mergeIndex = new Map(original.merges.map((m) => [rangeAddress(m), m]));
  for (const ref of Array.isArray(data.merges) ? data.merges : []) {
    if (typeof ref !== 'string') continue;
    const parts = ref.split(':');
    const first = parts[0] ?? '';
    const [startRow, startColumn] = parseAddress(first);
    const [endRow, endColumn] = parseAddress(parts[1] ?? first);
    const originalMerge = mergeIndex.get(
      rangeAddress({ startRow, startColumn, endRow, endColumn }),
    );
    // 保留未变化合并对象的字段顺序，避免原生网格同步产生空撤销记录。
    sheet.merges.push(
      originalMerge
        ? clone(originalMerge)
        : { startRow, startColumn, endRow, endColumn },
    );
  }
  for (const [kind, sizes] of [
    [$t('designer.rowHeight'), sheet.rowHeights],
    [$t('designer.columnWidth'), sheet.columnWidths],
  ] as const)
    for (const [index, size] of Object.entries(sizes))
      if (!Number.isFinite(size) || size < 2 || size > 500)
        throw new Error(
          $t('designer.dimensionBounds', [kind, Number(index) + 1]),
        );
  for (const cell of sheet.cells)
    if (cell.style.format === 'CNY_UPPER' && !cell.binding && !cell.expression)
      formatText(String(cell.value ?? ''), 'CNY_UPPER');
  return sheet;
}
export function shiftReportObjects(
  sheet: ReportSheet,
  axis: 'column' | 'row',
  start: number,
  delta: number,
) {
  const total = axis === 'row' ? sheet.rowCount : sheet.columnCount;
  if (total + delta < 1)
    throw new Error($t('designer.keepAtLeastOneRowAndOne'));
  const oldHeaderFirst =
    sheet.print.rangeMode === 'MANUAL' ? (sheet.print.range?.startRow ?? 0) : 0;
  const end = start + Math.abs(delta) - 1;
  const move = (n: number) => {
    if (delta > 0) return n >= start ? n + delta : n;
    if (n > end) return n + delta;
    return n >= start ? start : n;
  };
  for (const key of axis === 'row'
    ? (['hiddenRows', 'rowHiddenExpressions'] as const)
    : (['hiddenColumns'] as const)) {
    const entries = Object.entries(sheet[key] ?? {})
      .filter(
        ([index]) => delta > 0 || Number(index) < start || Number(index) > end,
      )
      .map(([index, value]) => [move(Number(index)), value]);
    if (key === 'rowHiddenExpressions')
      sheet.rowHiddenExpressions = Object.fromEntries(entries);
    else sheet[key] = Object.fromEntries(entries);
  }
  const endKey = axis === 'row' ? 'endRow' : 'endColumn';
  const startKey = axis === 'row' ? 'startRow' : 'startColumn';
  for (const range of [sheet.print.range, sheet.print.fixedFooter].filter(
    (value): value is Merge => !!value,
  )) {
    if (delta < 0 && range[startKey] >= start && range[endKey] <= end)
      throw new Error($t('designer.removePrintAreasOrFixedFootersIn'));
    range[startKey] = move(range[startKey]);
    range[endKey] = Math.min(
      total + delta - 1,
      delta < 0 && range[endKey] >= start && range[endKey] <= end
        ? start - 1
        : move(range[endKey]),
    );
    if (range[endKey] < range[startKey])
      throw new Error($t('designer.adjustPrintSettingsToAvoidAnInvalid'));
  }
  if (axis === 'row') {
    sheet.print.pageBreakBeforeRows = [
      ...new Set(
        (sheet.print.pageBreakBeforeRows ?? [])
          .filter((row) => delta > 0 || row < start || row > end)
          .map((entry) => move(entry)),
      ),
    ];
    const first =
      sheet.print.rangeMode === 'MANUAL'
        ? (sheet.print.range?.startRow ?? 0)
        : 0;
    const header = sheet.print.repeatHeaderRows;
    if (header) {
      if (delta < 0) {
        const removed = Math.max(
          0,
          Math.min(end, oldHeaderFirst + header - 1) -
            Math.max(start, oldHeaderFirst) +
            1,
        );
        sheet.print.repeatHeaderRows = header - removed;
      } else {
        const last = move(oldHeaderFirst + header - 1);
        sheet.print.repeatHeaderRows = Math.max(0, last - first + 1);
      }
    }
  }
  if (
    delta < 0 &&
    sheet.regions.some(
      (region) => region[startKey] >= start && region[endKey] <= end,
    )
  )
    throw new Error($t('designer.removeReportRegionsInTheSelectionFirst'));
  for (const region of sheet.regions) {
    region[startKey] = move(region[startKey]);
    region[endKey] = Math.max(region[startKey], move(region[endKey]));
  }
  for (const layer of sheet.layers) {
    const key = axis === 'row' ? 'anchorRow' : 'anchorColumn';
    layer[key] = Math.min(move(layer[key]), total + delta - 1);
  }
}
export function selectedCell(
  sheet: ReportSheet,
  row: number,
  column: number,
  index?: Map<string, ReportCell>,
): ReportCell {
  const key = `${row}:${column}`;
  let cell = index
    ? index.get(key)
    : sheet.cells.find((c) => c.row === row && c.column === column);
  if (!cell) {
    cell = {
      id: newId(),
      row,
      column,
      value: '',
      style: defaultStyle(),
      conditions: [],
    };
    sheet.cells.push(cell);
    index?.set(key, cell);
  }
  return cell;
}
export function contains(range: Merge, row: number, col: number) {
  return (
    row >= range.startRow &&
    row <= range.endRow &&
    col >= range.startColumn &&
    col <= range.endColumn
  );
}
