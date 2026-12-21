import type {
  ReportCell,
  ReportDefinition,
} from '../../../../api/designer/sys-report/model';

import { markRaw, toRaw } from 'vue';

import { requiredValue } from './required-value';

type Cells = Map<string, ReportCell[]>;
type CellEdit = { index: number; before?: ReportCell; after?: ReportCell };
interface Change {
  group?: symbol;
  metadata?: { before: ReportDefinition; after: ReportDefinition };
  edits: Map<string, CellEdit[]>;
  before: number;
  after: number;
}
function copy<T>(value: T): T {
  return JSON.parse(JSON.stringify(value));
}

// 单元格走写时复制。其余可变表单数据与编辑器隔离，避免图层拖动污染撤销基准。
function metadata(value: ReportDefinition): ReportDefinition {
  return { ...value, sheets: value.sheets.map((s) => ({ ...s, cells: [] })) };
}
export function editorDocument(value: ReportDefinition) {
  const result = copy(metadata(value));
  result.sheets.forEach((s, i) => {
    s.cells = markRaw([...toRaw(requiredValue(value.sheets[i]).cells)]);
  });
  return result;
}

export class ReportHistory {
  get canRedo() {
    return !this.pending && this.cursor < this.changes.length;
  }
  get canUndo() {
    return !!this.pending || this.cursor > 0;
  }
  get dirty() {
    return this.revision !== 0;
  }
  get value() {
    const result = copy(this.meta);
    for (const sheet of result.sheets) {
      const cells = this.cells.get(sheet.sysReportSheetId) ?? [];
      sheet.cells = this.shared ? markRaw([...cells]) : copy(cells);
    }
    return result;
  }
  private cells: Cells = new Map();
  private changes: Change[] = [];
  private cursor = 0;
  private meta!: ReportDefinition;
  // 输入期间只更新显示值。确认后才截断重做分支、淘汰最早记录。
  private pending?: Change;
  private revision = 0;
  private serial = 0;
  private shared = false;
  constructor(initial: ReportDefinition, immutableCells = false) {
    this.reset(initial, immutableCells);
  }
  cancelGroup(group: symbol) {
    if (this.pending) {
      if (this.pending.group !== group) return undefined;
      this.apply(this.pending, 'before');
      this.pending = undefined;
      return this.value;
    }
    if (this.changes[this.cursor - 1]?.group !== group) return undefined;
    const value = this.undo();
    this.changes.splice(this.cursor);
    return value;
  }
  commit(value: ReportDefinition, group?: symbol) {
    if (this.pending && this.pending.group !== group) this.finishGroup();
    const next = metadata(value);
    const edits = new Map<string, CellEdit[]>();
    const updated = new Map(
      value.sheets.map((s) => [s.sysReportSheetId, toRaw(s.cells)]),
    );
    for (const id of new Set([...updated.keys(), ...this.cells.keys()])) {
      const previous = this.cells.get(id) ?? [];
      const current = updated.get(id) ?? [];
      const delta: CellEdit[] = [];
      for (let i = 0; i < Math.max(previous.length, current.length); i++) {
        const after = current[i];
        const before = previous[i];
        if (
          before === after ||
          JSON.stringify(before) === JSON.stringify(after)
        )
          continue;
        delta.push({
          index: i,
          before,
          after: after && !this.shared ? copy(after) : after,
        });
      }
      if (delta.length > 0) edits.set(id, delta);
    }
    const change =
      JSON.stringify(this.meta) === JSON.stringify(next)
        ? undefined
        : { before: this.meta, after: copy(next) };
    if (!change && edits.size === 0) return false;
    const item: Change = {
      group,
      metadata: change,
      edits,
      before: this.revision,
      after: ++this.serial,
    };
    this.apply(item, 'after');
    // 公式栏同一次聚焦内逐字预览，仅同一工作表的同一格可以合并。
    const previous = this.pending;
    if (
      group &&
      previous?.group === group &&
      !change &&
      !previous.metadata &&
      edits.size === 1 &&
      previous.edits.size === 1
    ) {
      const [id, changes] = requiredValue(edits.entries().next().value);
      const prior = previous.edits.get(id);
      if (
        changes.length === 1 &&
        prior?.length === 1 &&
        requiredValue(changes[0]).index === requiredValue(prior[0]).index
      ) {
        previous.after = item.after;
        requiredValue(prior[0]).after = requiredValue(changes[0]).after;
        if (
          JSON.stringify(requiredValue(prior[0]).before) ===
          JSON.stringify(requiredValue(prior[0]).after)
        ) {
          this.pending = undefined;
          this.revision = previous.before;
        }
        return true;
      }
    }
    this.finishGroup();
    if (group) this.pending = item;
    else this.record(item);
    return true;
  }
  finishGroup(group?: symbol) {
    if (!this.pending || (group && group !== this.pending.group)) return;
    this.record(this.pending);
    this.pending = undefined;
  }
  redo() {
    if (this.canRedo)
      this.apply(requiredValue(this.changes[this.cursor++]), 'after');
    return this.value;
  }
  reset(value: ReportDefinition, immutableCells = false) {
    this.pending = undefined;
    this.shared = immutableCells;
    this.meta = copy(metadata(value));
    this.cells.clear();
    for (const sheet of value.sheets)
      this.cells.set(
        sheet.sysReportSheetId,
        immutableCells ? [...toRaw(sheet.cells)] : copy(sheet.cells),
      );
    this.changes = [];
    this.cursor = 0;
    this.revision = 0;
  }
  undo() {
    this.finishGroup();
    if (this.canUndo)
      this.apply(requiredValue(this.changes[--this.cursor]), 'before');
    return this.value;
  }
  private apply(item: Change, direction: 'after' | 'before') {
    if (item.metadata) this.meta = item.metadata[direction];
    for (const [id, edits] of item.edits) {
      const cells = this.cells.get(id) ?? [];
      for (const edit of edits) {
        const cell = edit[direction];
        if (cell) cells[edit.index] = cell;
        else {
          cells.length = edit.index;
          break;
        }
      }
      if (cells.length > 0) this.cells.set(id, cells);
      else this.cells.delete(id);
    }
    this.revision = item[direction];
  }
  private record(item: Change) {
    this.changes.splice(this.cursor);
    this.changes.push(item);
    // 保留当前状态和最多 59 次撤销。基准被淘汰也不会误报已保存。
    if (this.changes.length > 59) this.changes.shift();
    this.cursor = this.changes.length;
  }
}
