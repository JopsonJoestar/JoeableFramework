import type {
  CellStyle,
  Merge,
  ReportCell,
  ReportDefinition,
  ReportSheet,
} from '../../../../api/designer/sys-report/model';
import type { GwSheetCommand, PasteMode, SheetClipboard } from './commands';

import { $t } from '@joeable/core/locales';
import Spreadsheet from 'x-data-spreadsheet';
import zhCN from 'x-data-spreadsheet/src/locale/zh-cn';

import {
  assertCapacity,
  assertReportCapacity,
  captureClipboard,
  executeSheetCommand,
  parseClipboardText,
  pasteCells,
} from './commands';
import { fontStack } from './fonts';
import {
  contains,
  displayCellText,
  fitLabel,
  fromGrid,
  PX_PER_MM,
  selectedCell,
  toGrid,
} from './grid';
import { clone, defaultStyle, newSheet } from './model';
import { paperReference } from './paper';
import { borders, borderSides, borderWidths } from './style';

interface NativeBook {
  sheet: {
    focusing: boolean;
    reload(): void;
    getTableOffset(): {
      left: number;
      top: number;
      width: number;
      height: number;
    };
    verticalScrollbar: { move(value: { top: number }): void };
    horizontalScrollbar: { move(value: { left: number }): void };
    data: {
      viewRange?(): { sri: number; sci: number; eri: number; eci: number };
      rows?: {
        setCell(row: number, column: number, cell: object): void;
        deleteCell(row: number, column: number): void;
      };
      addStyle?(style: object): number;
      selector: {
        range: { sri: number; sci: number; eri: number; eci: number };
      };
      scroll: { x: number; y: number };
      settings: {
        style: { font: { name: string; size: number }; textwrap: boolean };
      };
      setSelectedCellText(text: string, state?: string): void;
      history: { add(value: unknown): void };
      getRect(range: { sri: number; sci: number; eri: number; eci: number }): {
        left: number;
        top: number;
        width: number;
        height: number;
      };
      getCellRectByXY(x: number, y: number): { ri: number; ci: number };
    };
    selector: {
      set(row: number, col: number): void;
      setEnd(row: number, col: number, moving?: boolean): void;
    };
    rowResizer: { finishedFn: (...args: unknown[]) => void };
    colResizer: { finishedFn: (...args: unknown[]) => void };
    undo: () => void;
    redo: () => void;
    editor: {
      inputText: string;
      areaOffset: unknown;
      clear(): void;
      setCell(
        cell: null | undefined | { text?: string; _report?: string },
        validator: unknown,
      ): void;
    };
    table: { draw: NativeDraw; render(): void };
  };
}
interface NativeDraw {
  el: HTMLCanvasElement;
  ctx: CanvasRenderingContext2D;
  border(style: string, color: string): NativeDraw;
  line(...points: Array<[number, number]>): NativeDraw;
}
type SimpleAction = 'copy' | 'cut' | 'paint-format' | 'redo' | 'undo';
export type GwSheetAction =
  | GwSheetCommand
  | { [K in SimpleAction]: { type: K } }[SimpleAction]
  | { type: 'paste'; mode?: PasteMode; text?: string };
export interface GwSheetState {
  range: Merge;
  style: CellStyle;
  mixed: Array<keyof CellStyle>;
  painting: boolean;
  merged: boolean;
}
interface Options {
  scale?: () => number;
  printInfo?: () => { range: Merge | null; excess: number; shrunk: boolean };
  rendered?: () => void;
  replace?: (range: Merge, text: string) => void;
  definition?: () => ReportDefinition;
  prepare?: (sheet: ReportSheet) => Promise<void>;
  context?: (event: { x: number; y: number; axis?: 'column' | 'row' }) => void;
  state?: (state: GwSheetState) => void;
}
Spreadsheet.locale('zh-cn', zhCN);
export class GwSheet {
  private active = false;
  private book: NativeBook & Spreadsheet;
  private clipboard?: SheetClipboard;
  private clipboardSystemReady = true;
  private coordinates = new Map<string, ReportSheet['cells'][number]>();
  private copyPending?: Promise<void>;
  private dead = false;
  private decorations = new Map<string, ReportSheet['cells'][number]>();
  private failures = 0;
  private guides = true;
  private listeners = new Set<(state: GwSheetState) => void>();
  private loading = false;
  private mergeAnchors = new Map<string, Merge>();
  private mergeColumns = new Map<number, Merge[]>();
  private nativeRender: () => void;
  private observer: ResizeObserver;
  private painting?: CellStyle;
  private paused = false;
  private pendingInput = false;
  private queue: Promise<void> = Promise.resolve();
  private queuedCopies = 0;
  private scope = new AbortController();
  private sheet: ReportSheet;
  private showHidden = true;
  private typing = false;
  private views = new Map<
    string,
    { range: Merge; scroll: { x: number; y: number } }
  >();
  constructor(
    private host: HTMLElement,
    sheet: ReportSheet,
    private change: (
      sheet: ReportSheet,
      source?: ReportSheet,
      group?: symbol,
    ) => void,
    private select: (range: Merge) => void,
    private undo: () => void,
    private redo: () => void,
    private error: (message: string) => void,
    private labels: () => Record<string, string> = () => ({}),
    private options: Options = {},
  ) {
    this.sheet = sheet;
    this.book = new Spreadsheet(host, {
      showBottomBar: false,
      showToolbar: false,
      showContextmenu: false,
      showGrid: true,
      view: { width: () => host.clientWidth, height: () => host.clientHeight },
      row: { len: sheet.rowCount, height: 7 * PX_PER_MM },
      col: {
        len: sheet.columnCount,
        width: 22 * PX_PER_MM,
        indexWidth: 46,
        minWidth: 20,
      },
    }) as NativeBook & Spreadsheet;
    const table = this.book.sheet.table;
    this.nativeRender = table.render.bind(table);
    table.render = () => {
      this.nativeRender();
      this.drawPaperGuides();
      this.drawCellDecorations();
      this.options.rendered?.();
    };
    this.book.sheet.data.settings.style.font.name = fontStack();
    const draw = this.book.sheet.table.draw;
    const drawBorder = draw.border.bind(draw);
    const drawLine = draw.line.bind(draw);
    let double = false;
    draw.border = (style, color) => {
      double = style === 'double';
      return drawBorder(double ? 'thin' : style, color);
    };
    draw.line = (...points) => {
      if (!double) return drawLine(...points);
      double = false;
      const first = points[0];
      const last = points.at(-1);
      if (!first || !last) return drawLine(...points);
      // 1.1.9 将双线当作零间隔虚线；在适配边界补齐真实双线。
      const offset = (0.65 * 96) / 72;
      const vertical = first[0] === last[0];
      const shifted = (direction: number): Array<[number, number]> =>
        points.map(([x, y]) => [
          x + (vertical ? offset * direction : 0),
          y + (vertical ? 0 : offset * direction),
        ]);
      drawLine(...shifted(-1));
      return drawLine(...shifted(1));
    };
    this.book.sheet.undo = undo;
    this.book.sheet.redo = redo;
    this.book.change(() => {
      if (!this.typing) this.syncNative();
    });
    const setCell = this.book.sheet.editor.setCell.bind(this.book.sheet.editor);
    this.book.sheet.editor.setCell = (cell, validator) => {
      const original = this.sheet.cells.find((c) => c.id === cell?._report);
      if (
        cell &&
        original &&
        !original.binding &&
        !original.expression &&
        cell.text === displayCellText(original, this.labels())
      )
        setCell({ ...cell, text: String(original.value ?? '') }, validator);
      else setCell(cell, validator);
      // 编辑框须遮住画布上的原文字，否则透明底色会形成重影。
      const input = host.querySelector<HTMLTextAreaElement>(
        '.x-spreadsheet-editor textarea',
      );
      if (input)
        input.style.backgroundColor = original?.style.background || '#ffffff';
    };
    const clear = this.book.sheet.editor.clear.bind(this.book.sheet.editor);
    this.book.sheet.editor.clear = () => {
      // 原生 clear 会提交隐藏输入框的残留文本；只有实际打开的编辑会话可以提交。
      if (!this.book.sheet.editor.areaOffset)
        this.book.sheet.editor.inputText = '';
      // 原生 clear 只提交非空字符串。区分清空已有值和从未改动的空单元格。
      else if (
        this.pendingInput &&
        !this.loading &&
        this.book.sheet.editor.inputText === ''
      )
        this.book.sheet.data.setSelectedCellText('', 'finished');
      this.pendingInput = false;
      clear();
    };
    this.book.on('cell-selected', () => this.selectionChanged());
    this.book.on('cells-selected', () => this.selectionChanged());
    for (const resizer of [
      this.book.sheet.rowResizer,
      this.book.sheet.colResizer,
    ]) {
      const finish = resizer.finishedFn;
      resizer.finishedFn = (...args) => {
        finish(...args);
        this.syncNative();
      };
    }
    this.load(sheet);
    host.tabIndex = 0;
    host.setAttribute('aria-label', $t('designer.reportGrid'));
    host.addEventListener(
      'focus',
      () => {
        this.active = true;
      },
      { signal: this.scope.signal },
    );
    host.addEventListener(
      'mousedown',
      (event) => {
        if (event.button === 0 && !this.editing(event.target))
          host.focus({ preventScroll: true });
      },
      { capture: true, signal: this.scope.signal },
    );
    const signal = this.scope.signal;
    host.addEventListener('mousemove', (event) => this.describeField(event), {
      signal,
    });
    host.addEventListener('mouseleave', () => host.removeAttribute('title'), {
      signal,
    });
    host.addEventListener('dblclick', (event) => this.fitBoundary(event), {
      capture: true,
      signal,
    });
    window.addEventListener(
      'pointerdown',
      (event) => {
        this.active =
          event.target instanceof Node && host.contains(event.target);
      },
      { capture: true, signal },
    );
    host.addEventListener(
      'mousedown',
      (event) => {
        if (event.button !== 2) return;
        event.preventDefault();
        event.stopImmediatePropagation();
        this.selectContext(event);
      },
      { capture: true, signal },
    );
    window.addEventListener(
      'mouseup',
      (event) => {
        if (this.active && this.painting && event.button === 0) {
          const patch = this.painting;
          this.painting = undefined;
          void this.execute({ type: 'style', patch });
        }
      },
      { signal },
    );
    host.addEventListener(
      'contextmenu',
      (event) => {
        event.preventDefault();
        event.stopPropagation();
        this.selectContext(event);
      },
      { signal },
    );
    window.addEventListener('keydown', (event) => this.keydown(event), {
      capture: true,
      signal,
    });
    window.addEventListener(
      'paste',
      (event) => {
        if (this.paused || !this.active || this.editing(event.target)) return;
        event.preventDefault();
        event.stopImmediatePropagation();
        void this.execute({
          type: 'paste',
          text: event.clipboardData?.getData('text/plain') ?? '',
        });
      },
      { capture: true, signal },
    );
    this.observer = new ResizeObserver(() => {
      // 面板折叠也会改变网格宽度。同步画布、鼠标捕获层和滚动条尺寸。
      if (!this.paused && host.clientWidth && host.clientHeight)
        this.book.sheet.reload();
    });
    this.observer.observe(host);
  }
  clearClipboard() {
    this.clipboard = undefined;
    this.painting = undefined;
  }
  destroy() {
    this.dead = true;
    this.scope.abort();
    this.observer.disconnect();
    this.listeners.clear();
    this.clipboard = undefined;
    this.book.sheet.table.render = this.nativeRender;
    this.book.destroy();
  }
  execute(
    action: GwSheetAction,
    edit?: { group: symbol; signal: AbortSignal },
  ): Promise<void> {
    const id = this.sheet.sysReportSheetId;
    const range = this.getSelection();
    const copy = action.type === 'copy' || action.type === 'cut';
    if (copy) this.queuedCopies++;
    if (action.type === 'paste' && this.queuedCopies > 0)
      action = { ...action, text: undefined };
    const next = this.queue
      .then(() =>
        edit?.signal.aborted
          ? undefined
          : this.perform(action, range, id, edit?.group),
      )
      .finally(() => {
        if (copy) this.queuedCopies--;
      });
    this.queue = next;
    return next;
  }
  finishEditing() {
    this.book.sheet.editor.clear();
  }
  getDefinition() {
    return clone(this.sheet);
  }
  getSelection(): Merge {
    const r = this.book.sheet.data.selector.range;
    return {
      startRow: Math.max(0, r.sri),
      endRow: Math.min(
        this.sheet.rowCount - 1,
        r.eri < 0 ? this.sheet.rowCount - 1 : r.eri,
      ),
      startColumn: Math.max(0, r.sci),
      endColumn: Math.min(
        this.sheet.columnCount - 1,
        r.eci < 0 ? this.sheet.columnCount - 1 : r.eci,
      ),
    };
  }
  getState(): GwSheetState {
    const range = this.getSelection();
    const normalize = (s: CellStyle): CellStyle => ({
      ...s,
      wrap: s.wrap !== false,
      strike: s.strike === true,
      format: s.format ?? null,
      borders: borders(s),
    });
    const style = normalize(
      this.coordinates.get(`${range.startRow}:${range.startColumn}`)?.style ??
        defaultStyle(),
    );
    if (
      range.startRow === range.endRow &&
      range.startColumn === range.endColumn
    )
      return {
        range,
        style: clone(style),
        mixed: [],
        painting: !!this.painting,
        merged: this.isMerged(range.startRow, range.startColumn),
      };
    const mixed = new Set<keyof CellStyle>();
    const merges = this.sheet.merges.filter(
      (m) =>
        m.startRow <= range.endRow &&
        m.endRow >= range.startRow &&
        m.startColumn <= range.endColumn &&
        m.endColumn >= range.startColumn,
    );
    const styles = this.sheet.cells
      .filter(
        (c) =>
          contains(range, c.row, c.column) &&
          !merges.some(
            (m) =>
              contains(m, c.row, c.column) &&
              (c.row !== m.startRow || c.column !== m.startColumn),
          ),
      )
      .map((c) => normalize(c.style));
    // 合并覆盖格没有独立显示样式，只有真正的空白格才参与默认样式比较。
    const covered = merges.reduce(
      (total, m) =>
        total +
        (Math.min(range.endRow, m.endRow) -
          Math.max(range.startRow, m.startRow) +
          1) *
          (Math.min(range.endColumn, m.endColumn) -
            Math.max(range.startColumn, m.startColumn) +
            1) -
        (contains(range, m.startRow, m.startColumn) ? 1 : 0),
      0,
    );
    if (
      styles.length <
      (range.endRow - range.startRow + 1) *
        (range.endColumn - range.startColumn + 1) -
        covered
    )
      styles.push(normalize(defaultStyle()));
    for (const s of styles)
      for (const key of Object.keys(style) as Array<keyof CellStyle>)
        if (JSON.stringify(style[key]) !== JSON.stringify(s[key]))
          mixed.add(key);
    return {
      range,
      style: clone(style),
      mixed: [...mixed],
      painting: !!this.painting,
      merged: this.isMerged(range.startRow, range.startColumn),
    };
  }
  hit(x: number, y: number) {
    return this.book.sheet.data.getCellRectByXY(x, y);
  }
  load(sheet: ReportSheet, _error?: (message: string) => void) {
    this.views.set(this.sheet.sysReportSheetId, {
      range: this.getSelection(),
      scroll: { ...this.book.sheet.data.scroll },
    });
    const saved = this.views.get(sheet.sysReportSheetId);
    const range = saved?.range ?? {
      startRow: 0,
      endRow: 0,
      startColumn: 0,
      endColumn: 0,
    };
    const scroll = saved?.scroll ?? { x: 0, y: 0 };
    this.loading = true;
    this.book.sheet.editor.inputText = '';
    this.book.sheet.editor.clear();
    this.sheet = sheet;
    this.reindex();
    this.book.loadData(toGrid(sheet, this.labels(), this.showHidden));
    const data = this.book.sheet.data;
    const setText = data.setSelectedCellText.bind(data);
    data.history.add = () => {};
    data.setSelectedCellText = (text, state = 'input') => {
      this.pendingInput = state === 'input';
      this.typing = state === 'input';
      try {
        setText(text, state);
      } finally {
        this.typing = false;
      }
      if (state === 'finished' && !this.loading && !this.dead) {
        const { sri: row, sci: column } = data.selector.range;
        const original = this.coordinates.get(`${row}:${column}`);
        if (!data.rows || row < 0 || column < 0) {
          this.syncNative();
          return;
        }
        if (
          original &&
          (original.binding || original.expression || original.diagonal)
        ) {
          const display = displayCellText(
            original,
            this.labels(),
            this.showHidden,
          );
          if (text !== display) {
            setText(display, 'finished');
            this.options.replace?.(this.getSelection(), text);
          }
          return;
        }
        if (text === String(original?.value ?? '')) {
          if (original)
            setText(
              displayCellText(original, this.labels(), this.showHidden),
              'finished',
            );
          else data.rows.deleteCell(row, column);
          return;
        }
        try {
          const next = executeSheetCommand(
            this.sheet,
            {
              startRow: row,
              endRow: row,
              startColumn: column,
              endColumn: column,
            },
            { type: 'content', value: text },
            this.definition(),
          );
          assertReportCapacity(this.definition(), [next]);
          this.change(next);
          this.update(next);
        } catch (error) {
          this.fail(error);
          this.load(this.sheet);
        }
      }
    };
    Object.assign(this.book.sheet.data.settings.style.font, {
      name: fontStack(),
      size: 10.5,
    });
    this.book.sheet.data.settings.style.textwrap = true;
    Object.assign(this.book.sheet.data.scroll, scroll);
    this.book.sheet.selector.set(
      Math.min(range.startRow, sheet.rowCount - 1),
      Math.min(range.startColumn, sheet.columnCount - 1),
    );
    this.book.sheet.selector.setEnd(
      Math.min(range.endRow, sheet.rowCount - 1),
      Math.min(range.endColumn, sheet.columnCount - 1),
      false,
    );
    this.book.reRender();
    this.loading = false;
    this.notify();
  }
  origin() {
    return this.book.sheet.getTableOffset();
  }
  pause(value: boolean) {
    this.paused = value;
    this.active = false;
    this.book.sheet.focusing = false;
    if (!value) this.book.sheet.reload();
  }
  rect(row: number, column: number) {
    return this.book.sheet.data.getRect({
      sri: row,
      sci: column,
      eri: row,
      eci: column,
    });
  }
  reveal(range: Merge) {
    this.setSelection(range);
    const b = this.book.sheet;
    const table = b.getTableOffset();
    const r = this.rect(range.startRow, range.startColumn);
    const { x, y } = b.data.scroll;
    if (r.left < 0 || r.left + r.width > table.width)
      b.horizontalScrollbar.move({ left: Math.max(0, x + r.left - 1) });
    if (r.top < 0 || r.top + r.height > table.height)
      b.verticalScrollbar.move({ top: Math.max(0, y + r.top - 1) });
  }
  setGuides(visible: boolean) {
    this.guides = visible;
    this.book.sheet.table.render();
  }
  setSelection(range: Merge) {
    this.book.sheet.selector.set(range.startRow, range.startColumn);
    this.book.sheet.selector.setEnd(range.endRow, range.endColumn, false);
    this.book.reRender();
    this.selectionChanged();
  }
  setShowHidden(value: boolean) {
    this.finishEditing();
    this.showHidden = value;
    this.load(this.sheet);
  }
  async settled() {
    const failures = this.failures;
    let queued;
    do {
      queued = this.queue;
      await queued;
    } while (queued !== this.queue);
    return failures === this.failures;
  }
  subscribe(listener: (state: GwSheetState) => void) {
    this.listeners.add(listener);
    listener(this.getState());
    return () => this.listeners.delete(listener);
  }
  // 只有单元格内容或样式变化时可复用原生行列、选择器和滚动位置。
  update(next: ReportSheet) {
    const data = this.book.sheet.data;
    const previous = this.sheet;
    const meta = (s: ReportSheet) => JSON.stringify({ ...s, cells: undefined });
    const sameMeta =
      (Object.keys(next) as (keyof ReportSheet)[]).every(
        (k) => k === 'cells' || next[k] === previous[k],
      ) && Object.keys(next).length === Object.keys(previous).length;
    if (
      !data.rows ||
      !data.addStyle ||
      (!sameMeta && meta(previous) !== meta(next)) ||
      Math.abs(previous.cells.length - next.cells.length) > 64
    ) {
      this.load(next);
      return;
    }
    const modified = next.cells.filter(
      (c) => this.coordinates.get(`${c.row}:${c.column}`) !== c,
    );
    if (modified.length > 64) {
      this.load(next);
      return;
    }
    const removed: ReportSheet['cells'] = [];
    if (previous.cells.length !== next.cells.length || modified.length > 0) {
      // 插入、删除、位置变化都允许改变数组顺序，不能假设同下标即同一坐标。
      const changed = new Set(modified.map((c) => `${c.row}:${c.column}`));
      const added = modified.filter(
        (c) => !this.coordinates.has(`${c.row}:${c.column}`),
      ).length;
      if (previous.cells.length + added !== next.cells.length) {
        const present = new Set(next.cells.map((c) => `${c.row}:${c.column}`));
        for (const [key, c] of this.coordinates)
          if (!present.has(key)) {
            removed.push(c);
            this.coordinates.delete(key);
            this.decorations.delete(key);
          }
      }
      for (const key of changed) this.decorations.delete(key);
    }
    this.sheet = next;
    for (const c of modified) this.indexCell(c);
    const patch = toGrid(
      {
        ...next,
        cells: modified,
        merges: [...modified, ...removed].flatMap((c) => {
          const merge = this.mergeAnchors.get(`${c.row}:${c.column}`);
          return merge ? [merge] : [];
        }),
      },
      this.labels(),
      this.showHidden,
    );
    for (const c of removed) {
      // 清空末个内容时仍需保留空合并格的主格标记。
      const anchor = patch.rows[c.row]?.cells?.[c.column];
      if (anchor?.merge) data.rows.setCell(c.row, c.column, anchor);
      else data.rows.deleteCell(c.row, c.column);
    }
    for (const c of modified) {
      const value = patch.rows[c.row]?.cells?.[c.column];
      if (!value) continue;
      const style = patch.styles[value.style ?? 0];
      if (style) value.style = data.addStyle(style);
      data.rows.setCell(c.row, c.column, value);
    }
    this.book.sheet.table.render();
    this.notify();
  }
  private definition() {
    return (
      this.options.definition?.() ?? {
        sheets: [this.sheet],
        links: [],
        datasets: [],
        reportCode: '',
        reportName: '',
        schemaVersion: 1,
        version: 0,
        disabled: false,
      }
    );
  }
  private describeField(event: MouseEvent) {
    if (this.paused || this.dead) return;
    const { x, y } = this.pointer(event);
    const { ri, ci } = this.hit(x, y);
    const merge = this.mergeColumns
      .get(ci)
      ?.find((m) => ri >= m.startRow && ri <= m.endRow);
    const binding = this.coordinates.get(
      `${merge?.startRow ?? ri}:${merge?.startColumn ?? ci}`,
    )?.binding;
    if (!binding) {
      if (this.host.title) this.host.removeAttribute('title');
      return;
    }
    const dataset = this.definition().datasets.find(
      (d) => d.sysReportDatasetId === binding.datasetId,
    );
    const field = dataset?.fields.find(
      (f) => f.sysReportDatasetFieldId === binding.fieldId,
    );
    const title =
      dataset && field
        ? `${dataset.datasetName} · ${field.fieldName} (${
            dataset.datasetCode
          }.${field.fieldCode} · ${field.dataType})`
        : $t('designer.invalidFieldBinding');
    if (this.host.title !== title) this.host.title = title;
  }
  private drawCellDecorations() {
    const { ctx, el } = this.book.sheet.table.draw;
    const height = Number.parseFloat(el.style.height);
    const width = Number.parseFloat(el.style.width);
    if (!width || !height) return;
    const origin = this.origin();
    ctx.save();
    ctx.setTransform(el.width / width, 0, 0, el.height / height, 0, 0);
    ctx.beginPath();
    ctx.rect(origin.left, origin.top, width - origin.left, height - origin.top);
    ctx.clip();
    const visible = this.book.sheet.data.viewRange?.();
    if (visible) {
      ctx.fillStyle = '#0d9488';
      for (let row = visible.sri; row <= visible.eri; row++)
        for (let col = visible.sci; col <= visible.eci; col++) {
          const field = this.coordinates.get(`${row}:${col}`);
          if (!field?.binding || (field.hidden && !this.showHidden)) continue;
          const b = this.rect(row, col);
          const merge = this.mergeAnchors.get(`${row}:${col}`);
          const end = merge ? this.rect(merge.endRow, merge.endColumn) : b;
          const h = end.top + end.height - b.top;
          const w = end.left + end.width - b.left;
          if (w < 5 || h < 5) continue;
          const x = origin.left + b.left;
          const y = origin.top + b.top;
          // 仅覆盖画布内的设计标签。单元格原始文本、换行样式和输出尺寸不变。
          const s = field.style;
          ctx.save();
          ctx.beginPath();
          ctx.rect(x + 1.5, y + 1.5, w - 3, h - 3);
          ctx.clip();
          ctx.fillStyle = s.background || '#fff';
          ctx.fillRect(x, y, w, h);
          ctx.fillStyle = '#0d9488';
          ctx.fillRect(x + 2, y + 3, 2, Math.min(6, h - 5));
          ctx.font = `${
            (s.italic ? 'italic ' : '') +
            (s.bold ? '700 ' : '400 ') +
            Math.min((s.fontSize * 96) / 72, h - 4)
          }px ${fontStack(s.fontFamily)}`;
          ctx.textAlign = s.align;
          ctx.textBaseline = 'middle';
          ctx.fillStyle = s.color;
          const label = fitLabel(
            displayCellText(field, this.labels(), this.showHidden),
            w - 10,
            (t) => ctx.measureText(t).width,
          );
          const tx =
            x +
            (() => {
              if (s.align === 'left') {
                return 6;
              }
              if (s.align === 'right') {
                return w - 4;
              }
              return w / 2 + 1;
            })();
          ctx.fillText(label, tx, y + h / 2);
          ctx.restore();
        }
    }
    for (const cell of this.decorations.values()) {
      const marked =
        this.showHidden &&
        (cell.hidden ||
          cell.hiddenExpression ||
          this.sheet.hiddenRows?.[cell.row] ||
          this.sheet.hiddenColumns?.[cell.column] ||
          this.sheet.rowHiddenExpressions?.[cell.row]);
      if (!cell.diagonal && !marked) continue;
      if (
        !this.showHidden &&
        (this.sheet.hiddenRows?.[cell.row] ||
          this.sheet.hiddenColumns?.[cell.column])
      )
        continue;
      const merge = this.mergeAnchors.get(`${cell.row}:${cell.column}`);
      if (
        visible &&
        (cell.row > visible.eri ||
          cell.column > visible.eci ||
          (merge?.endRow ?? cell.row) < visible.sri ||
          (merge?.endColumn ?? cell.column) < visible.sci)
      )
        continue;
      const box = this.rect(cell.row, cell.column);
      const end = this.rect(
        merge?.endRow ?? cell.row,
        merge?.endColumn ?? cell.column,
      );
      const h = end.top + end.height - box.top;
      const w = end.left + end.width - box.left;
      const x = box.left + origin.left;
      const y = box.top + origin.top;
      if (
        this.showHidden &&
        (cell.hidden ||
          cell.hiddenExpression ||
          this.sheet.hiddenRows?.[cell.row] ||
          this.sheet.hiddenColumns?.[cell.column] ||
          this.sheet.rowHiddenExpressions?.[cell.row])
      ) {
        ctx.fillStyle = '#b45309';
        ctx.fillRect(x + 2, y + 2, 5, 5);
      }
      if (!cell.diagonal || (cell.hidden && !this.showHidden)) continue;
      ctx.fillStyle = cell.style.background;
      ctx.fillRect(x + 1, y + 1, w - 2, h - 2);
      const edges = borders(cell.style);
      const line = borderSides.map((side) => edges[side]).find(Boolean) ?? {
        style: 'thin' as const,
        color: cell.style.color,
      };
      ctx.strokeStyle = line.color;
      ctx.lineWidth = (borderWidths[line.style] * 96) / 72;
      ctx.setLineDash(
        (() => {
          if (line.style === 'dashed') {
            return [4, 8 / 3];
          }
          if (line.style === 'dotted') {
            return [4 / 3, 8 / 3];
          }
          return [];
        })(),
      );
      ctx.beginPath();
      ctx.moveTo(x, y + (cell.diagonal.direction === 'UP' ? h : 0));
      ctx.lineTo(x + w, y + (cell.diagonal.direction === 'UP' ? 0 : h));
      ctx.stroke();
      ctx.save();
      ctx.beginPath();
      ctx.rect(x + 1, y + 1, w - 2, h - 2);
      ctx.clip();
      ctx.fillStyle = cell.style.color;
      ctx.font = `${cell.style.italic ? 'italic ' : ''}${cell.style.bold ? '700' : '400'} ${(cell.style.fontSize * 96) / 72}px ${fontStack(cell.style.fontFamily)}`;
      for (const [i, label] of [
        cell.diagonal.first,
        cell.diagonal.second,
      ].entries()) {
        const right = (i === 0) === (cell.diagonal.direction === 'DOWN');
        ctx.textAlign = right ? 'right' : 'left';
        ctx.textBaseline = i === 0 ? 'top' : 'bottom';
        ctx.fillText(label, x + (right ? w - 3 : 3), y + (i === 0 ? 3 : h - 3));
      }
      ctx.restore();
    }
    ctx.restore();
  }
  private drawPaperGuides() {
    if (!this.guides) return;
    const reference = paperReference(this.sheet.print);
    if (!reference) return;
    const { ctx, el } = this.book.sheet.table.draw;
    const height = Number.parseFloat(el.style.height);
    const width = Number.parseFloat(el.style.width);
    if (!width || !height) return;
    const { left, top } = this.origin();
    const { x, y } = this.book.sheet.data.scroll;
    const info = this.options.printInfo?.();
    const range =
      info?.range ??
      (this.sheet.print.rangeMode === 'MANUAL' ? this.sheet.print.range : null);
    const first = range
      ? this.rect(range.startRow, range.startColumn)
      : { left: -x, top: -y };
    const right = left + first.left + reference.width * PX_PER_MM;
    const bottom = top + first.top + reference.height * PX_PER_MM;
    ctx.save();
    ctx.setTransform(el.width / width, 0, 0, el.height / height, 0, 0);
    ctx.beginPath();
    ctx.rect(left, top, width - left, height - top);
    ctx.clip();
    ctx.beginPath();
    ctx.strokeStyle = '#1677ff';
    ctx.lineWidth = 1.5;
    ctx.setLineDash([2.5, 2.5]);
    ctx.moveTo(right, top);
    ctx.lineTo(right, height);
    ctx.moveTo(left, bottom);
    ctx.lineTo(width, bottom);
    ctx.stroke();
    const { pageBreakBeforeRows } = this.sheet.print;
    if (range) {
      const last = this.rect(range.endRow, range.endColumn);
      if (info?.shrunk) {
        ctx.fillStyle = 'rgba(245, 139, 20, .16)';
        const excess = info.excess * PX_PER_MM;
        ctx.fillRect(
          left + last.left + last.width - excess,
          top + first.top,
          excess,
          last.top + last.height - first.top,
        );
      }
      ctx.strokeStyle = '#008000';
      ctx.setLineDash([6, 3]);
      ctx.strokeRect(
        left + first.left,
        top + first.top,
        last.left + last.width - first.left,
        last.top + last.height - first.top,
      );
    }
    if (pageBreakBeforeRows?.length) {
      ctx.beginPath();
      ctx.strokeStyle = '#d97706';
      ctx.setLineDash([8, 4]);
      for (const row of pageBreakBeforeRows) {
        const boundary = top + this.rect(row, 0).top;
        if (boundary < top || boundary > height) continue;
        ctx.moveTo(left, boundary);
        ctx.lineTo(width, boundary);
      }
      ctx.stroke();
    }
    ctx.restore();
  }
  private editing(target: EventTarget | null) {
    return (
      target instanceof Element &&
      !!target.closest(
        'input:not(.x-spreadsheet-selector input),textarea:not(.x-spreadsheet-selector textarea),[contenteditable="true"]',
      )
    );
  }
  private fail(error: unknown) {
    this.error(
      error instanceof Error
        ? error.message
        : $t('designer.gridOperationFailed'),
    );
  }
  private fitBoundary(event: MouseEvent) {
    if (this.paused || this.dead) return;
    const { x, y } = this.pointer(event);
    const origin = this.origin();
    if (y < 0 || y > origin.top || x <= origin.left) return;
    const { ci } = this.hit(x - 4, y);
    if (ci < 0 || ci >= this.sheet.columnCount) return;
    const col = this.rect(0, ci);
    if (Math.abs(x - origin.left - col.left - col.width) > 6) return;
    event.preventDefault();
    event.stopImmediatePropagation();
    const current = this.getSelection();
    if (
      ci < current.startColumn ||
      ci > current.endColumn ||
      current.startColumn === current.endColumn
    )
      this.setSelection({
        startColumn: ci,
        endColumn: ci,
        startRow: 0,
        endRow: this.sheet.rowCount - 1,
      });
    void this.execute({ type: 'auto-column-width' });
  }
  private indexCell(cell: ReportSheet['cells'][number]) {
    const key = `${cell.row}:${cell.column}`;
    this.coordinates.set(key, cell);
    if (
      cell.diagonal ||
      cell.hidden ||
      cell.hiddenExpression ||
      this.sheet.hiddenRows?.[cell.row] ||
      this.sheet.hiddenColumns?.[cell.column] ||
      this.sheet.rowHiddenExpressions?.[cell.row]
    )
      this.decorations.set(key, cell);
  }
  private isMerged(row: number, column: number) {
    return (
      this.mergeColumns
        .get(column)
        ?.some((m) => row >= m.startRow && row <= m.endRow) ?? false
    );
  }
  private keydown(event: KeyboardEvent) {
    if (this.paused) {
      this.book.sheet.focusing = false;
      return;
    }
    if (
      this.active &&
      this.editing(event.target) &&
      event.target instanceof Node &&
      this.host.contains(event.target)
    ) {
      if (event.key === 'Escape' && !event.isComposing) {
        event.preventDefault();
        event.stopImmediatePropagation();
        this.load(this.sheet);
        this.host.focus({ preventScroll: true });
        return;
      }
      this.book.sheet.focusing =
        (event.key === 'Enter' || event.key === 'Tab') &&
        !event.altKey &&
        !event.isComposing;
      return;
    }
    const menu =
      event.target instanceof Element &&
      event.target.closest(
        '[role="menu"],[role="dialog"],.ant-popover,.field-handles,.detail-tools',
      );
    if (
      !this.active ||
      this.editing(event.target) ||
      event.isComposing ||
      menu
    ) {
      this.book.sheet.focusing = false;
      return;
    }
    this.book.sheet.focusing = true;
    const ctrl = event.ctrlKey || event.metaKey;
    const key = event.key.toLowerCase();
    let action: GwSheetAction | undefined;
    if (ctrl) {
      if (key === 'z') action = { type: event.shiftKey ? 'redo' : 'undo' };
      else if (key === 'y') action = { type: 'redo' };
      else if (key === 'c' || key === 'x')
        action = { type: key === 'c' ? 'copy' : 'cut' };
      else if (key === 'v') {
        if (event.shiftKey || event.altKey)
          action = { type: 'paste', mode: event.altKey ? 'format' : 'text' };
      } else if (key === 'b' || key === 'i' || key === 'u') {
        const property = ({ b: 'bold', i: 'italic', u: 'underline' } as const)[
          key
        ];
        action = {
          type: 'style',
          patch: { [property]: !this.getState().style[property] },
        };
      }
    } else if (key === 'delete' || key === 'backspace')
      action = { type: 'clear-content' };
    else if (key === 'escape') {
      this.painting = undefined;
      this.clipboard = undefined;
      this.notify();
    } else if (key === 'f10' && event.shiftKey) {
      const host = this.host.getBoundingClientRect();
      const origin = this.origin();
      const range = this.getSelection();
      const r = this.rect(range.startRow, range.startColumn);
      this.options.context?.({
        x: host.left + (origin.left + r.left) * (this.options.scale?.() ?? 1),
        y:
          host.top +
          (origin.top + r.top + r.height) * (this.options.scale?.() ?? 1),
      });
      event.preventDefault();
      event.stopImmediatePropagation();
      return;
    }
    if (action) {
      event.preventDefault();
      event.stopImmediatePropagation();
      void this.execute(action);
    }
  }
  private notify() {
    const state = this.getState();
    this.options.state?.(state);
    this.listeners.forEach((fn) => fn(state));
  }
  private async perform(
    action: GwSheetAction,
    range: Merge,
    id: string,
    group?: symbol,
  ) {
    try {
      if (this.dead) return;
      if (id !== this.sheet.sysReportSheetId)
        throw new Error($t('designer.theTargetSheetChangedTryAgain'));
      this.finishEditing();
      if (action.type === 'undo') {
        this.undo();
        return;
      }
      if (action.type === 'redo') {
        this.redo();
        return;
      }
      if (action.type === 'paint-format') {
        this.painting = this.painting ? undefined : this.getState().style;
        this.notify();
        return;
      }
      if (action.type === 'copy' || action.type === 'cut') {
        this.clipboard = captureClipboard(
          this.sheet,
          range,
          action.type === 'cut',
          this.labels(),
        );
        try {
          const pending = navigator.clipboard.writeText(this.clipboard.text);
          this.copyPending = pending;
          await pending;
          if (this.copyPending === pending) this.copyPending = undefined;
          this.clipboardSystemReady = true;
        } catch {
          this.clipboardSystemReady = false;
          this.copyPending = undefined;
          this.error($t('designer.copiedInsideTheDesignerUsePasteOn'));
        }
        return;
      }
      let consumeCut = false;
      let next: ReportSheet, source: ReportSheet | undefined;
      if (action.type === 'paste') {
        const targetId = id;
        const targetRange = range;
        let text = action.text;
        if (this.copyPending) {
          await this.copyPending.catch(() => undefined);
          text = undefined;
        }
        if (
          text === undefined &&
          (!this.clipboard || this.clipboardSystemReady)
        ) {
          try {
            text = await navigator.clipboard.readText();
          } catch {
            if (!this.clipboard)
              throw new Error($t('designer.selectTheGridAndPressCtrlV'));
          }
        }
        if (this.dead) return;
        if (this.sheet.sysReportSheetId !== targetId)
          throw new Error($t('designer.theDestinationSheetChangedPasteAgain'));
        let clipboard = this.clipboard;
        let externalText = false;
        if (!clipboard && text === '') return;
        const normalize = (value: string) =>
          value.replaceAll('\r\n', '\n').replaceAll('\r', '\n');
        if (
          !clipboard ||
          (text !== undefined && normalize(text) !== normalize(clipboard.text))
        ) {
          if (action.mode === 'format')
            throw new Error($t('designer.copyCellsInTheDesignerBeforePasting'));
          const external = newSheet();
          const rows = parseClipboardText(text ?? '');
          external.rowCount = rows.length;
          external.columnCount = Math.max(1, ...rows.map((r) => r.length));
          assertCapacity(external);
          const index = new Map<string, ReportCell>();
          rows.forEach((row, r) =>
            row.forEach((value, c) => {
              selectedCell(external, r, c, index).value = value;
            }),
          );
          clipboard = captureClipboard(
            external,
            {
              startRow: 0,
              endRow: rows.length - 1,
              startColumn: 0,
              endColumn: external.columnCount - 1,
            },
            false,
          );
          externalText = true;
        }
        next = pasteCells(
          this.sheet,
          targetRange,
          clipboard,
          action.mode ?? (externalText ? 'text' : 'all'),
          this.definition(),
          this.labels(),
        );
        if (
          clipboard.cut &&
          clipboard.sheetId !== this.sheet.sysReportSheetId
        ) {
          const original = this.definition().sheets.find(
            (s) => s.sysReportSheetId === clipboard.sheetId,
          );
          if (!original)
            throw new Error($t('designer.theSourceSheetWasDeleted'));
          source = clone(original);
          source.cells = source.cells.filter(
            (c) => !contains(clipboard.range, c.row, c.column),
          );
          source.merges = source.merges.filter(
            (m) =>
              !contains(clipboard.range, m.startRow, m.startColumn) ||
              !contains(clipboard.range, m.endRow, m.endColumn),
          );
        }
        consumeCut = clipboard.cut;
      } else
        next = executeSheetCommand(
          this.sheet,
          range,
          action,
          this.definition(),
        );
      const owner = this.sheet;
      assertReportCapacity(this.definition(), source ? [next, source] : [next]);
      if (
        action.type === 'paste' ||
        action.type === 'style' ||
        action.type === 'clear-format'
      )
        await this.options.prepare?.(next);
      if (this.dead) return;
      if (id !== this.sheet.sysReportSheetId)
        throw new Error($t('designer.theTargetSheetChangedTryAgain'));
      if (this.sheet !== owner)
        throw new Error($t('designer.contentChangedTryAgain'));
      this.change(next, source, group);
      this.update(next);
      if (consumeCut) this.clipboard = undefined;
    } catch (error) {
      this.failures++;
      this.fail(error);
    }
  }
  private pointer(event: MouseEvent) {
    const box = this.book.sheet.table.draw.el.getBoundingClientRect();
    const scale = this.options.scale?.() ?? 1;
    return {
      x: (event.clientX - box.left) / scale,
      y: (event.clientY - box.top) / scale,
    };
  }
  private reindex() {
    this.coordinates.clear();
    this.decorations.clear();
    this.mergeAnchors.clear();
    this.mergeColumns.clear();
    for (const merge of this.sheet.merges) {
      this.mergeAnchors.set(`${merge.startRow}:${merge.startColumn}`, merge);
      for (
        let col = merge.startColumn;
        col <= Math.min(199, merge.endColumn);
        col++
      ) {
        const list = this.mergeColumns.get(col) ?? [];
        list.push(merge);
        this.mergeColumns.set(col, list);
      }
    }
    for (const cell of this.sheet.cells) this.indexCell(cell);
  }
  private selectContext(event: MouseEvent) {
    this.finishEditing();
    const rect = this.host
      .querySelector('.x-spreadsheet-overlayer')
      ?.getBoundingClientRect();
    if (!rect) return;
    const scale = this.options.scale?.() ?? 1;
    const hit = this.hit(
      (event.clientX - rect.left) / scale,
      (event.clientY - rect.top) / scale,
    );
    const range = this.getSelection();
    const col = hit.ci < 0 ? 0 : Math.min(hit.ci, this.sheet.columnCount - 1);
    const row = hit.ri < 0 ? 0 : Math.min(hit.ri, this.sheet.rowCount - 1);
    let axis: 'column' | 'row' | undefined;
    if (hit.ci < 0) axis = 'row';
    else if (hit.ri < 0) axis = 'column';
    if (
      axis === 'row' &&
      !(
        row >= range.startRow &&
        row <= range.endRow &&
        range.startColumn === 0 &&
        range.endColumn === this.sheet.columnCount - 1
      )
    )
      this.setSelection({
        startRow: row,
        endRow: row,
        startColumn: 0,
        endColumn: this.sheet.columnCount - 1,
      });
    else if (
      axis === 'column' &&
      !(
        col >= range.startColumn &&
        col <= range.endColumn &&
        range.startRow === 0 &&
        range.endRow === this.sheet.rowCount - 1
      )
    )
      this.setSelection({
        startRow: 0,
        endRow: this.sheet.rowCount - 1,
        startColumn: col,
        endColumn: col,
      });
    else if (axis === undefined && !contains(range, row, col))
      this.setSelection({
        startRow: row,
        endRow: row,
        startColumn: col,
        endColumn: col,
      });
    if (event.type === 'contextmenu')
      this.options.context?.({ x: event.clientX, y: event.clientY, axis });
  }
  private selectionChanged() {
    if (this.loading) return;
    this.select(this.getSelection());
    this.notify();
  }
  private syncNative() {
    if (this.loading || this.dead) return;
    try {
      const next = fromGrid(
        this.book.getData(),
        this.sheet,
        this.labels(),
        this.showHidden,
      );
      assertCapacity(next);
      assertReportCapacity(this.definition(), [next]);
      if (JSON.stringify(next) !== JSON.stringify(this.sheet)) {
        this.sheet = next;
        this.reindex();
        this.change(next);
      }
      this.notify();
    } catch (error) {
      this.load(this.sheet);
      this.fail(error);
    }
  }
}
