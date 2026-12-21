import { describe, expect, it } from 'vitest';

import {
  captureClipboard,
  executeSheetCommand,
  nextSheetName,
  parseClipboardText,
  pasteCells,
  validateSheetName,
} from './commands';
import { fromGrid, selectedCell, toGrid } from './grid';
import { paginate } from './layout';
import { clone, newReport, newSheet, ReportHistory } from './model';
import { requiredValue } from './required-value';
import { borders, pageBorders } from './style';

import '../sys-report-test-locale';
const range = { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 };
function fixture() {
  const d = newReport();
  return { d, s: requiredValue(d.sheets[0]) };
}

describe('打印范围随行列删除移动', () => {
  function manual() {
    const { d, s } = fixture();
    s.print.rangeMode = 'MANUAL';
    s.print.range = { startRow: 5, endRow: 10, startColumn: 0, endColumn: 3 };
    s.print.repeatHeaderRows = 2;
    return { d, s };
  }

  it.each(['delete-row', 'delete-column'] as const)(
    '完整删除打印范围时拒绝 %s 且不改变原模板',
    (type) => {
      const { d, s } = manual();
      const before = clone(s);
      const selection =
        type === 'delete-row'
          ? { ...range, startRow: 5, endRow: 10 }
          : { ...range, startColumn: 0, endColumn: 3 };
      expect(() => executeSheetCommand(s, selection, { type }, d)).toThrow(
        '打印范围或固定表尾',
      );
      expect(s).toEqual(before);
    },
  );

  it.each([
    [0, 0, 4, 9, 2],
    [0, 1, 3, 8, 2],
    [3, 5, 3, 7, 1],
    [5, 5, 5, 9, 1],
    [5, 6, 5, 8, 0],
    [6, 6, 5, 9, 1],
    [8, 8, 5, 9, 2],
    [9, 10, 5, 8, 2],
    [10, 10, 5, 9, 2],
    [11, 12, 5, 10, 2],
  ])('删除行 %i..%i 保留范围和表头边界', (start, end, first, last, headers) => {
    const { d, s } = manual();
    const before = clone(s);
    const next = executeSheetCommand(
      s,
      { ...range, startRow: start, endRow: end },
      { type: 'delete-row' },
      d,
    );
    expect(next.print.range).toEqual({
      startRow: first,
      endRow: last,
      startColumn: 0,
      endColumn: 3,
    });
    expect(next.print.repeatHeaderRows).toBe(headers);
    expect(s).toEqual(before);
  });

  it.each([
    [1, 1, 1, 3],
    [2, 2, 2, 3],
    [4, 4, 2, 3],
    [3, 4, 2, 2],
    [5, 6, 2, 4],
  ])('删除列 %i..%i 不引入范围外内容', (start, end, first, last) => {
    const { d, s } = manual();
    requiredValue(s.print.range).startColumn = 2;
    requiredValue(s.print.range).endColumn = 4;
    s.print.fixedFooter = { ...requiredValue(s.print.range), startRow: 10 };
    const next = executeSheetCommand(
      s,
      { ...range, startColumn: start, endColumn: end },
      { type: 'delete-column' },
      d,
    );
    expect(next.print.range).toMatchObject({
      startColumn: first,
      endColumn: last,
    });
    expect(next.print.fixedFooter).toMatchObject({
      startColumn: first,
      endColumn: last,
    });
    expect(next.print.repeatHeaderRows).toBe(2);
  });

  it('部分删除固定表尾时收缩末端，整段删除时拒绝且不改变原模板', () => {
    const { d, s } = manual();
    s.print.fixedFooter = { ...requiredValue(s.print.range), startRow: 9 };
    const next = executeSheetCommand(
      s,
      { ...range, startRow: 10, endRow: 10 },
      { type: 'delete-row' },
      d,
    );
    expect(requiredValue(next.print.range).endRow).toBe(9);
    expect(next.print.fixedFooter).toMatchObject({ startRow: 9, endRow: 9 });
    const before = clone(s);
    for (const [startRow, endRow] of [
      [9, 10],
      [5, 10],
    ]) {
      expect(() =>
        executeSheetCommand(
          s,
          {
            ...range,
            startRow: requiredValue(startRow),
            endRow: requiredValue(endRow),
          },
          { type: 'delete-row' },
          d,
        ),
      ).toThrow('打印范围或固定表尾');
      expect(s).toEqual(before);
    }
  });

  it.each([
    [0, 7, 12, 2],
    [5, 7, 12, 2],
    [6, 5, 12, 4],
    [7, 5, 12, 2],
  ])('插入位置 %i 保持原有范围及表头规则', (start, first, last, headers) => {
    const { d, s } = manual();
    const next = executeSheetCommand(
      s,
      { ...range, startRow: start, endRow: start },
      { type: 'insert-row', count: 2 },
      d,
    );
    expect(next.print.range).toMatchObject({ startRow: first, endRow: last });
    expect(next.print.repeatHeaderRows).toBe(headers);
  });

  it('自动范围删除表头仅扣除实际表头行', () => {
    const { d, s } = fixture();
    s.print.repeatHeaderRows = 2;
    const next = executeSheetCommand(s, range, { type: 'delete-row' }, d);
    expect(next.print.repeatHeaderRows).toBe(1);
    expect(next.print.rangeMode).toBe('AUTO');
    expect(next.print.range).toBeUndefined();
  });

  it('撤销和重做完整恢复打印范围、表尾和表头', () => {
    const { d, s } = manual();
    s.print.fixedFooter = { ...requiredValue(s.print.range), startRow: 9 };
    const history = new ReportHistory(d);
    const next = clone(d);
    next.sheets[0] = executeSheetCommand(
      s,
      { ...range, startRow: 10, endRow: 10 },
      { type: 'delete-row' },
      d,
    );
    history.commit(next);
    expect(history.undo()).toEqual(d);
    expect(history.redo()).toEqual(next);
  });

  it.each([0, 10])(
    '删除第 %i 行后各打印页保留完整表头且不输出范围外内容',
    (row) => {
      const { d, s } = manual();
      s.print.height = 50;
      for (const [index, text] of [
        '表头一',
        '表头二',
        '甲',
        '乙',
        '丙',
        '末行',
        '范围外',
      ].entries())
        selectedCell(s, 5 + index, 0).value = text;
      const next = executeSheetCommand(
        s,
        { ...range, startRow: row, endRow: row },
        { type: 'delete-row' },
        d,
      );
      const pages = paginate(
        {
          runId: 'run',
          sysReportId: 'report',
          version: 0,
          reportName: '边界回归',
          sheets: [next],
          pagination: {
            [next.sysReportSheetId]: {
              range: requiredValue(next.print.range),
              blocks: [],
              breakBeforeRows: [],
              footerStartRow: null,
            },
          },
        },
        {},
        {
          font: '',
          measureText: (text: string) => ({ width: text.length * 6 }),
        } as CanvasRenderingContext2D,
      ).pages;
      expect(pages.length).toBeGreaterThan(1);
      for (const page of pages) {
        const lines = page.items.flatMap((item) => item.lines);
        expect(lines).toContain('表头一');
        expect(lines).toContain('表头二');
        expect(lines).not.toContain('范围外');
        expect(row === 10 && lines.includes('末行')).toBe(false);
      }
    },
  );
});
describe('gwSheet 命令事务', () => {
  it('拖入字段后同步网格保留单元格顺序，不产生额外撤销记录', () => {
    const { d, s } = fixture();
    selectedCell(s, 8, 0).value = '已有内容';
    const next = executeSheetCommand(
      s,
      { startRow: 2, endRow: 2, startColumn: 1, endColumn: 1 },
      { type: 'binding', datasetId: 'a'.repeat(32), fieldId: 'b'.repeat(32) },
      d,
    );
    expect(JSON.stringify(fromGrid(toGrid(next), next))).toBe(
      JSON.stringify(next),
    );
  });
  it('清空未使用的选区不创建单元格或改变模板', () => {
    const { d, s } = fixture();
    expect(
      executeSheetCommand(
        s,
        { ...range, endRow: 3, endColumn: 2 },
        { type: 'clear-content' },
        d,
      ),
    ).toEqual(s);
  });
  it('批量插入同步稳定 ID、尺寸、合并、区域与图层；原定义不变', () => {
    const { d, s } = fixture();
    const c = selectedCell(s, 2, 1);
    c.value = '明细';
    s.rowHeights[2] = 12;
    s.merges.push({ startRow: 1, endRow: 3, startColumn: 0, endColumn: 1 });
    const before = clone(s);
    const next = executeSheetCommand(
      s,
      { ...range, startRow: 2, endRow: 2 },
      { type: 'insert-row', count: 3 },
      d,
    );
    expect(s).toEqual(before);
    expect(next.cells[0]).toMatchObject({ id: c.id, row: 5 });
    expect(next.rowHeights[5]).toBe(12);
    expect(next.merges[0]?.endRow).toBe(6);
    expect(next.rowCount).toBe(s.rowCount + 3);
  });
  it('删除部分合并范围正确收缩，并拒绝仍被引用的单元格', () => {
    const { d, s } = fixture();
    s.merges.push({ startRow: 1, endRow: 2, startColumn: 0, endColumn: 0 });
    expect(
      executeSheetCommand(
        s,
        { ...range, startRow: 2, endRow: 2 },
        { type: 'delete-row' },
        d,
      ).merges,
    ).toHaveLength(0);
    const dependent = selectedCell(s, 3, 0);
    const source = selectedCell(s, 0, 0);
    dependent.expression = `cells['${source.id}']`;
    expect(() =>
      executeSheetCommand(s, range, { type: 'delete-row' }, d),
    ).toThrow('引用');
    expect(s.rowCount).toBe(40);
  });
  it('超过容量的行列与样式操作在提交前拒绝', () => {
    const { d, s } = fixture();
    expect(() =>
      executeSheetCommand(s, range, { type: 'insert-column', count: 200 }, d),
    ).toThrow('容量');
    expect(() =>
      executeSheetCommand(
        s,
        { ...range, endRow: 9999, endColumn: 199 },
        { type: 'style', patch: { bold: true } },
        d,
      ),
    ).toThrow('20000');
    expect(s.cells).toHaveLength(0);
  });
  it('选区边框、换行与删除线在网格往返后不丢失', () => {
    const { d, s } = fixture();
    let next = executeSheetCommand(
      s,
      { ...range, endRow: 1, endColumn: 1 },
      {
        type: 'border',
        preset: 'outside',
        line: { style: 'dashed', color: '#ff0000' },
      },
      d,
    );
    next = executeSheetCommand(
      next,
      { ...range, endRow: 1, endColumn: 1 },
      { type: 'style', patch: { wrap: false, strike: true } },
      d,
    );
    expect(borders(requiredValue(next.cells[0]).style)).toMatchObject({
      top: { style: 'dashed' },
      left: { color: '#ff0000' },
    });
    expect(fromGrid(toGrid(next), next)).toEqual(next);
    next = executeSheetCommand(
      next,
      { ...range, endRow: 1, endColumn: 1 },
      {
        type: 'border',
        preset: 'none',
        line: { style: 'thin', color: '#000000' },
      },
      d,
    );
    expect(
      next.cells.every(
        (c) => !c.style.border && Object.keys(borders(c.style)).length === 0,
      ),
    ).toBe(true);
  });
  it('格式刷覆盖空白格，清除格式保留内容、绑定及 ID', () => {
    const { d, s } = fixture();
    const cell = selectedCell(s, 0, 0);
    cell.value = '原值';
    cell.binding = { datasetId: 'dataset', fieldId: 'field' };
    cell.style.bold = true;
    const next = executeSheetCommand(s, range, { type: 'clear-format' }, d);
    expect(next.cells[0]).toMatchObject({
      id: cell.id,
      value: '原值',
      binding: cell.binding,
      style: { bold: false },
    });
    expect(
      executeSheetCommand(
        s,
        { ...range, endColumn: 2 },
        { type: 'style', patch: { bold: true } },
        d,
      ).cells,
    ).toHaveLength(3);
  });
});
describe('剪贴板与 Sheet', () => {
  it('带引号的 Excel 文本保留制表符、空白、换行及双引号', () => {
    expect(
      parseClipboardText('"甲\t乙"\t"行一\n行二"\r\n\t"引号""文本"\r\n'),
    ).toEqual([
      ['甲\t乙', '行一\n行二'],
      ['', '引号"文本'],
    ]);
    expect(() => parseClipboardText('"未闭合')).toThrow('引号');
    expect(() =>
      parseClipboardText(Array.from({ length: 201 }, () => 1).join('\t')),
    ).toThrow('容量');
  });
  it('复制生成新 ID 并重写选区内部表达式，源数据和绑定不变', () => {
    const { d, s } = fixture();
    const a = selectedCell(s, 0, 0);
    const b = selectedCell(s, 0, 1);
    a.binding = { datasetId: 'data', fieldId: 'field' };
    b.expression = `cells['${a.id}']`;
    const clip = captureClipboard(s, { ...range, endColumn: 1 }, false);
    const next = pasteCells(
      s,
      { ...range, startRow: 2, endRow: 2 },
      clip,
      'all',
      d,
    );
    const copied = requiredValue(
      next.cells.find((c) => c.row === 2 && c.column === 0),
    );
    expect(copied.id).not.toBe(a.id);
    expect(copied.binding).toEqual(a.binding);
    expect(
      next.cells.find((c) => c.row === 2 && c.column === 1)?.expression,
    ).toBe(`cells['${copied.id}']`);
    expect(s.cells).toHaveLength(2);
  });
  it('仅文本解除绑定；仅格式扩展到选区而不覆盖内容', () => {
    const { d, s } = fixture();
    const a = selectedCell(s, 0, 0);
    a.binding = { datasetId: 'data', fieldId: 'field' };
    a.style.bold = true;
    const clip = captureClipboard(s, range, false, { field: 'items.amount' });
    const text = pasteCells(
      s,
      { ...range, startColumn: 1, endColumn: 1 },
      clip,
      'text',
      d,
      { field: 'items.amount' },
    );
    expect(text.cells.find((c) => c.column === 1)).toMatchObject({
      value: '{{items.amount}}',
      binding: null,
      expression: null,
      style: { bold: false },
    });
    selectedCell(s, 1, 1).value = '保留';
    const format = pasteCells(
      s,
      { ...range, startRow: 1, endRow: 2, startColumn: 1, endColumn: 2 },
      clip,
      'format',
      d,
    );
    expect(
      format.cells.find((c) => c.row === 1 && c.column === 1),
    ).toMatchObject({ value: '保留', style: { bold: true } });
    expect(
      format.cells.filter((c) => c.row >= 1).every((c) => c.style.bold),
    ).toBe(true);
  });
  it.each([true, false])(
    '剪切后更改合并结构时拒绝过期粘贴，初始合并 %s',
    (merged) => {
      const { d, s } = fixture();
      const source = { ...range, endColumn: 1 };
      selectedCell(s, 0, 0).value = '标题';
      if (merged) s.merges.push(source);
      const clip = captureClipboard(s, source, true);
      s.merges = merged ? [] : [source];
      const other = newSheet('目标');
      d.sheets.push(other);
      for (const sheet of d.sheets) {
        expect(() =>
          pasteCells(
            sheet,
            { ...range, startRow: 4, endRow: 4 },
            clip,
            'all',
            d,
          ),
        ).toThrow('剪切来源');
      }
      expect(s.cells[0]?.value).toBe('标题');
      expect(other.cells).toEqual([]);
    },
  );

  it('剪切支持重叠移动并保留 ID，来源被编辑后拒绝粘贴', () => {
    const { d, s } = fixture();
    const a = selectedCell(s, 0, 0);
    const b = selectedCell(s, 0, 1);
    a.value = '甲';
    b.value = '乙';
    const clip = captureClipboard(s, { ...range, endColumn: 1 }, true);
    const next = pasteCells(
      s,
      { ...range, startColumn: 1, endColumn: 1 },
      clip,
      'all',
      d,
    );
    expect(next.cells.find((c) => c.column === 1)?.id).toBe(a.id);
    expect(next.cells.find((c) => c.column === 2)?.id).toBe(b.id);
    expect(next.cells.some((c) => c.column === 0)).toBe(false);
    a.value = '变化';
    expect(() => pasteCells(s, range, clip, 'all', d)).toThrow('来源已改变');
  });
  it('跨 Sheet 剪切保留 ID，阻止来源或覆盖目标的悬空引用', () => {
    const { d, s } = fixture();
    const a = selectedCell(s, 0, 0);
    a.value = '跨页';
    const target = newSheet('目标');
    d.sheets.push(target);
    const clip = captureClipboard(s, range, true);
    expect(pasteCells(target, range, clip, 'all', d).cells[0]?.id).toBe(a.id);
    const referenced = selectedCell(target, 0, 0);
    selectedCell(target, 1, 0).expression = `cells['${referenced.id}']`;
    expect(() => pasteCells(target, range, clip, 'all', d)).toThrow('引用');
  });
  it('sheet 名称规则和复制命名不修改历史名称', () => {
    const { d, s } = fixture();
    expect(nextSheetName('Sheet1', d.sheets)).toBe('Sheet1 (2)');
    for (const name of ['', 'a/b', 'x'.repeat(32), 'sheet1'])
      expect(() => validateSheetName(name, d.sheets)).toThrow('Sheet 名称');
    s.sheetName = '历史名称'.repeat(15);
    expect(() =>
      validateSheetName('合法名称', d.sheets, s.sysReportSheetId),
    ).not.toThrow();
  });
});
describe('新样式统一输出', () => {
  it('金额展示采用十进制半偶舍入并保留大数原值', () => {
    const { s } = fixture();
    const cell = selectedCell(s, 0, 0);
    cell.style.format = '0.00';
    for (const [input, expected] of [
      ['0.025', '0.02'],
      ['0.035', '0.04'],
      ['-0.001', '-0.00'],
      ['12345678901234567890.005', '12345678901234567890.00'],
    ]) {
      cell.value = input ?? '';
      const grid = toGrid(s);
      expect(grid.rows[0]?.cells?.[0]?.text).toBe(expected);
      expect(fromGrid(grid, s).cells[0]?.value).toBe(input);
    }
  });
  it('合并单元格保留四边外框，共用边改色时同步相邻单元格', () => {
    const { d, s } = fixture();
    s.merges.push({ ...range, endColumn: 1 });
    let next = executeSheetCommand(
      s,
      { ...range, endColumn: 1 },
      {
        type: 'border',
        preset: 'outside',
        line: { style: 'thin', color: '#ff0000' },
      },
      d,
    );
    expect(
      Object.keys(borders(requiredValue(next.cells[0]).style)),
    ).toHaveLength(4);
    selectedCell(next, 0, 2);
    next = executeSheetCommand(
      next,
      { ...range, endColumn: 1 },
      {
        type: 'border',
        preset: 'right',
        line: { style: 'medium', color: '#0000ff' },
      },
      d,
    );
    expect(
      borders(requiredValue(next.cells.find((c) => c.column === 2)).style).left,
    ).toEqual({ style: 'medium', color: '#0000ff' });
  });
  it('关闭换行保留全部文字，固定行高且不生成额外页面', () => {
    const { s } = fixture();
    s.rowCount = 1;
    s.columnCount = 1;
    const c = selectedCell(s, 0, 0);
    c.value = '很长的中文'.repeat(50);
    c.style.wrap = false;
    const context = {
      font: '',
      measureText: (text: string) => ({ width: text.length * 8 }),
    } as CanvasRenderingContext2D;
    const page = requiredValue(
      paginate(
        {
          runId: 'run',
          sysReportId: 'report',
          version: 0,
          reportName: '输出',
          sheets: [s],
          pagination: Object.fromEntries(
            [s].map((sheet) => [
              sheet.sysReportSheetId,
              {
                get range() {
                  return {
                    startRow: 0,
                    endRow: sheet.rowCount - 1,
                    startColumn: 0,
                    endColumn: sheet.columnCount - 1,
                  };
                },
                blocks: [],
                breakBeforeRows: [],
                footerStartRow: null,
              },
            ]),
          ),
        },
        {},
        context,
      ).pages[0],
    );
    expect(page.items[0]?.lines).toEqual([c.value]);
    expect(page.items[0]?.height).toBe(7);
  });
  it('共用边去重，并保留分边颜色、虚线和双线', () => {
    const { s } = fixture();
    const a = selectedCell(s, 0, 0);
    const b = selectedCell(s, 0, 1);
    a.style.borders = { right: { style: 'dashed', color: '#ff0000' } };
    b.style.borders = {
      left: { style: 'thick', color: '#00ff00' },
      top: { style: 'double', color: '#0000ff' },
    };
    const edges = pageBorders(
      {
        sheetId: s.sysReportSheetId,
        width: 210,
        height: 297,
        scale: 1,
        items: [
          { elementId: a.id, x: 0, y: 0, width: 22, height: 7, lines: [] },
          { elementId: b.id, x: 22, y: 0, width: 22, height: 7, lines: [] },
        ],
      },
      new Map(s.cells.map((c) => [c.id, c])),
    );
    expect(edges).toHaveLength(3);
    expect(edges.some((e) => e.color === '#ff0000')).toBe(false);
    expect(edges.filter((e) => e.color === '#0000ff')).toHaveLength(2);
  });
});
