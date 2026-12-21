import { describe, expect, it } from 'vitest';

import { executeSheetCommand } from './commands';
import { selectedCell } from './grid';
import { ReportHistory } from './history';
import { newReport, newSheet } from './model';
import { requiredValue } from './required-value';

import '../sys-report-test-locale';

describe('编辑会话与差量历史', () => {
  it('保存基准、分支及60个状态的容量独立', () => {
    const value = newReport();
    const history = new ReportHistory(value);
    expect(history.commit(value)).toBe(false);
    value.reportName = '一';
    history.commit(value);
    expect(history.dirty).toBe(true);
    history.undo();
    expect(history.dirty).toBe(false);
    value.reportName = '二';
    history.commit(value);
    expect(history.canRedo).toBe(false);
    for (let i = 0; i < 65; i++) {
      value.reportName = String(i);
      history.commit(value);
    }
    let count = 0;
    while (history.canUndo) {
      history.undo();
      count++;
    }
    expect(count).toBe(59);
    expect(history.dirty).toBe(true);
    history.reset(value);
    expect(history.dirty).toBe(false);
    expect(history.canUndo).toBe(false);
  });
  it('公式栏连续输入按焦点分组，取消或改回原值恢复基准', () => {
    const value = newReport();
    const cell = selectedCell(requiredValue(value.sheets[0]), 0, 0);
    cell.value = '原值';
    const history = new ReportHistory(value);
    const group = Symbol('group');
    for (const text of ['甲', '甲乙', '甲乙丙']) {
      cell.value = text;
      history.commit(value, group);
    }
    expect(history.undo().sheets[0]?.cells[0]?.value).toBe('原值');
    expect(history.dirty).toBe(false);
    expect(history.redo().sheets[0]?.cells[0]?.value).toBe('甲乙丙');
    expect(history.cancelGroup(Symbol('report'))).toBeUndefined();
    expect(history.cancelGroup(group)?.sheets[0]?.cells[0]?.value).toBe('原值');
    expect(history.canRedo).toBe(false);
    for (const text of ['测试', '原值']) {
      cell.value = text;
      history.commit(value, group);
    }
    expect(history.dirty).toBe(false);
  });
  it('撤销后临时编辑再取消或改回原值，保留重做分支', () => {
    const value = newReport();
    const cell = selectedCell(requiredValue(value.sheets[0]), 0, 0);
    cell.value = 'A';
    const history = new ReportHistory(value);
    cell.value = 'B';
    history.commit(value);
    history.undo();
    const group = Symbol('group');
    cell.value = 'C';
    history.commit(value, group);
    expect(history.cancelGroup(group)?.sheets[0]?.cells[0]?.value).toBe('A');
    expect(history.canRedo).toBe(true);
    history.commit(value, group);
    cell.value = 'A';
    history.commit(value, group);
    expect(history.dirty).toBe(false);
    expect(history.canRedo).toBe(true);
    expect(history.redo().sheets[0]?.cells[0]?.value).toBe('B');
  });
  it('满容量取消编辑仍能回到原始状态', () => {
    const value = newReport();
    const cell = selectedCell(requiredValue(value.sheets[0]), 0, 0);
    const history = new ReportHistory(value);
    for (let i = 0; i < 59; i++) {
      cell.value = String(i);
      history.commit(value);
    }
    const group = Symbol('group');
    cell.value = '临时输入';
    history.commit(value, group);
    history.cancelGroup(group);
    for (let i = 0; i < 59; i++) {
      expect(history.canUndo).toBe(true);
      history.undo();
    }
    expect(history.dirty).toBe(false);
  });
  it('跨表剪切、重排、工作表移除可原子恢复', () => {
    const value = newReport();
    const first = requiredValue(value.sheets[0]);
    const other = newSheet('二');
    value.sheets.push(other);
    const source = selectedCell(first, 0, 0);
    source.value = '中文';
    selectedCell(first, 1, 0).value = false;
    const history = new ReportHistory(value, true);
    other.cells = [{ ...source, row: 1 }];
    first.cells = first.cells.slice(1);
    history.commit(value);
    const restored = history.undo();
    expect(requiredValue(restored.sheets[0]).cells.map((c) => c.value)).toEqual(
      ['中文', false],
    );
    expect(requiredValue(restored.sheets[1]).cells).toEqual([]);
    expect(history.redo()).toEqual(value);
    value.sheets.reverse();
    history.commit(value);
    value.sheets.pop();
    history.commit(value);
    expect(history.undo().sheets.map((s) => s.cells[0]?.value)).toEqual([
      '中文',
      false,
    ]);
    expect(history.undo().sheets.map((s) => s.cells[0]?.value)).toEqual([
      false,
      '中文',
    ]);
    expect(history.undo()).toEqual(restored);
  });
  it('单元格编辑保留同一表内其他对象，表达式和绑定可撤销', () => {
    const value = newReport();
    const sheet = requiredValue(value.sheets[0]);
    selectedCell(sheet, 0, 0).value = '原值';
    const untouched = selectedCell(sheet, 1, 1);
    const history = new ReportHistory(value, true);
    const range = { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 };
    const next = executeSheetCommand(
      sheet,
      range,
      { type: 'expression', value: '1+2' },
      value,
    );
    expect(next.cells[1]).toBe(untouched);
    expect(requiredValue(sheet.cells[0]).value).toBe('原值');
    value.sheets = [next];
    history.commit(value);
    value.sheets = [
      executeSheetCommand(
        next,
        range,
        { type: 'binding', fieldId: 'f', datasetId: 'd' },
        value,
      ),
    ];
    history.commit(value);
    expect(
      requiredValue(requiredValue(history.undo().sheets[0]).cells[0])
        .expression,
    ).toBe('1+2');
    expect(
      requiredValue(requiredValue(history.undo().sheets[0]).cells[0]).value,
    ).toBe('原值');
  });
});
