import { describe, expect, it, vi } from 'vitest';

import { selectedCell } from './grid';
import { GwSheet } from './gwsheet';
import { newSheet } from './model';

import '../sys-report-test-locale';

describe('选区显示样式', () => {
  it('合并主格输入、撤销为无内容时保留合并跨度且不重载工作表', () => {
    const sheet = newSheet();
    sheet.merges.push({ startRow: 0, endRow: 0, startColumn: 0, endColumn: 2 });
    const deleteCell = vi.fn();
    const load = vi.fn();
    const setCell = vi.fn();
    const data = { rows: { setCell, deleteCell }, addStyle: () => 0 };
    const grid = Object.assign(Object.create(GwSheet.prototype), {
      sheet,
      mergeAnchors: new Map(),
      mergeColumns: new Map(),
      decorations: new Map(),
      book: { sheet: { data, table: { render: vi.fn() } } },
      coordinates: new Map(),
      labels: () => ({}),
      notify: vi.fn(),
      load,
    });
    grid.reindex();
    const next = { ...sheet, cells: [...sheet.cells] };
    selectedCell(next, 0, 0).value = '合并标题';
    grid.update(next);
    expect(setCell).toHaveBeenLastCalledWith(
      0,
      0,
      expect.objectContaining({ text: '合并标题', merge: [0, 2] }),
    );
    grid.update(sheet);
    expect(setCell).toHaveBeenLastCalledWith(0, 0, { text: '', merge: [0, 2] });
    expect(deleteCell).not.toHaveBeenCalled();
    expect(load).not.toHaveBeenCalled();
  });
  it('合并标题忽略覆盖格样式，真实独立空白格仍产生混合字号', () => {
    const sheet = newSheet();
    const range = { startRow: 0, endRow: 0, startColumn: 0, endColumn: 3 };
    sheet.merges.push({ ...range });
    selectedCell(sheet, 0, 0).style.fontSize = 24;
    selectedCell(sheet, 0, 1).style.fontSize = 11;
    const grid = Object.assign(Object.create(GwSheet.prototype), {
      sheet,
      mergeAnchors: new Map(),
      mergeColumns: new Map(),
      decorations: new Map(),
      coordinates: new Map(sheet.cells.map((c) => [`${c.row}:${c.column}`, c])),
      getSelection: () => range,
    });
    grid.reindex();
    expect(grid.getState().style.fontSize).toBe(24);
    expect(grid.getState().mixed).not.toContain('fontSize');
    range.endColumn = 4;
    expect(grid.getState().mixed).toContain('fontSize');
    selectedCell(sheet, 0, 4).style.fontSize = 24;
    expect(grid.getState().mixed).not.toContain('fontSize');
    selectedCell(sheet, 0, 4).style.fontSize = 18;
    expect(grid.getState().mixed).toContain('fontSize');
  });
});
