import type { ExpandedReport } from '../../../../api/designer/sys-report/model';

import { describe, expect, it } from 'vitest';

import { captureClipboard, executeSheetCommand, pasteCells } from './commands';
import { adjustDecimals, formatText, moneyUpper } from './formats';
import { fromGrid, selectedCell, toGrid } from './grid';
import { autoFitSizes, paginate } from './layout';
import { newReport, newSheet } from './model';
import { requiredValue } from './required-value';

import '../sys-report-test-locale';

const context = {
  measureText: (s: string) => ({ width: s.length * 7 }),
} as CanvasRenderingContext2D;
describe('基础编辑与打印', () => {
  it('复制同步隐藏条件引用，粘贴普通内容清除原斜线类型', () => {
    const d = newReport();
    const s = requiredValue(d.sheets[0]);
    const a = selectedCell(s, 0, 0);
    const b = selectedCell(s, 0, 1);
    a.hiddenExpression = `cells['${b.id}'] > 0`;
    b.value = 1;
    const next = pasteCells(
      s,
      { startRow: 2, endRow: 2, startColumn: 0, endColumn: 0 },
      captureClipboard(
        s,
        { startRow: 0, endRow: 0, startColumn: 0, endColumn: 1 },
        false,
      ),
      'all',
      d,
    );
    expect(selectedCell(next, 2, 0).hiddenExpression).toContain(
      selectedCell(next, 2, 1).id,
    );
    expect(selectedCell(next, 2, 0).hiddenExpression).not.toContain(b.id);
    a.diagonal = { direction: 'DOWN', first: '甲', second: '乙' };
    const plain = pasteCells(
      s,
      { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 },
      captureClipboard(
        s,
        { startRow: 0, endRow: 0, startColumn: 1, endColumn: 1 },
        false,
      ),
      'all',
      d,
    );
    expect(selectedCell(plain, 0, 0).diagonal).toBeNull();
    expect(() =>
      executeSheetCommand(
        s,
        { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 },
        { type: 'content', value: '覆盖' },
        d,
      ),
    ).toThrow('斜线');
  });
  it('动态合并不能单独粘贴到所属明细之外，原模板保持完整', () => {
    const d = newReport();
    const s = requiredValue(d.sheets[0]);
    const a = selectedCell(s, 0, 0);
    a.dynamicMerge = { mode: 'EQUAL', regionId: 'region' };
    s.regions.push({
      id: 'region',
      type: 'DETAIL',
      datasetId: 'dataset',
      direction: 'ROWS',
      startRow: 0,
      endRow: 0,
      startColumn: 0,
      endColumn: 0,
      headerRows: 0,
      footerRows: 0,
      groupFieldIds: [],
      aggregate: 'SUM',
    });
    expect(() =>
      pasteCells(
        s,
        { startRow: 2, endRow: 2, startColumn: 0, endColumn: 0 },
        captureClipboard(
          s,
          { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 },
          false,
        ),
        'all',
        d,
      ),
    ).toThrow('不能脱离');
    expect(s.cells).toHaveLength(1);
    expect(requiredValue(s.cells[0]).dynamicMerge).toEqual({
      mode: 'EQUAL',
      regionId: 'region',
    });
  });
  it.each([
    ['0', '零元整'],
    ['123.45', '壹佰贰拾叁元肆角伍分'],
    ['-10.01', '负壹拾元零壹分'],
    ['0.05', '零元伍分'],
    ['100000001', '壹亿零壹元整'],
    ['100010001', '壹亿零壹万零壹元整'],
    ['1.005', '壹元整'],
    ['1.015', '壹元零贰分'],
  ])('金额 %s 高精度显示为 %s', (value, result) =>
    expect(moneyUpper(value)).toBe(result),
  );
  it('非法和超限金额拒绝，null 显示和原始文本不改变', () => {
    expect(() => moneyUpper('abc')).toThrow('有效数值');
    expect(() => moneyUpper('1000000000000')).toThrow('超过');
    expect(moneyUpper('')).toBe('');
    expect(formatText('999999999999.99', 'CNY_UPPER')).toContain('玖分');
  });
  it('小数位保留符号、分组、百分比和高精度', () => {
    expect(adjustDecimals("'¥'#,##0.00", 1)).toBe("'¥'#,##0.000");
    expect(adjustDecimals('0%', -1)).toBe('0%');
    expect(
      formatText('12345678901234567890.1234567', adjustDecimals('#,##0.00', 3)),
    ).toBe('12,345,678,901,234,567,890.12346');
    expect(formatText('0.12345', '0.000%')).toBe('12.345%');
    expect(() => adjustDecimals('date:yyyy-MM-dd', 1)).toThrow('自定义');
  });
  it('自动尺寸跳过绑定、列宽跳过跨列合并，拒绝超限且不改变原模板', () => {
    const s = newSheet();
    selectedCell(s, 0, 0).value = 'abc';
    selectedCell(s, 1, 0).expression = 'ROWNO()';
    const range = { startRow: 0, endRow: 1, startColumn: 0, endColumn: 0 };
    expect(autoFitSizes(s, range, false, context)[0]).toBeGreaterThan(2);
    expect(s.columnWidths[0]).toBe(15);
    selectedCell(s, 0, 0).value = 'x'.repeat(1000);
    expect(() => autoFitSizes(s, range, false, context)).toThrow('超过');
    s.merges = [{ ...range, endColumn: 1 }];
    expect(autoFitSizes(s, range, false, context)[0]).toBe(2);
  });
  it('隐藏显示往返保留内容、条件和行列配置，尺寸统一 2mm 下限', () => {
    const d = newReport();
    const s = requiredValue(d.sheets[0]);
    const c = selectedCell(s, 0, 0);
    c.value = false;
    c.hidden = true;
    s.hiddenRows = { 0: true };
    s.hiddenColumns = { 1: true };
    expect(toGrid(s).rows[0]?.cells?.[0]?.text).toBe('◌ false');
    expect(fromGrid(toGrid(s, {}, false), s, {}, false)).toEqual(s);
    expect(() =>
      executeSheetCommand(
        s,
        { startRow: 0, endRow: 0, startColumn: 0, endColumn: 0 },
        { type: 'row-height', value: 1 },
        d,
      ),
    ).toThrow('2–500');
  });
  it('动态合并跨页重复文字，片段覆盖所有行且记录不拆分', () => {
    const s = newSheet();
    s.rowCount = 30;
    s.columnCount = 2;
    s.rowHeights = Object.fromEntries(
      Array.from({ length: 30 }, (_, i) => [i, 20]),
    );
    const label = selectedCell(s, 0, 0);
    label.value = '固定标签';
    for (let r = 0; r < 30; r++) selectedCell(s, r, 1).value = String(r);
    const report: ExpandedReport = {
      runId: 'r',
      sysReportId: 't',
      version: 0,
      reportName: '测试',
      sheets: [s],
      pagination: {
        [s.sysReportSheetId]: {
          range: { startRow: 0, endRow: 29, startColumn: 0, endColumn: 1 },
          blocks: Array.from({ length: 15 }, (_, i) => ({
            startRow: i * 2,
            endRow: i * 2 + 1,
            startColumn: 0,
            endColumn: 1,
          })),
          breakBeforeRows: [],
          footerStartRow: null,
          dynamicMerges: [
            {
              startRow: 0,
              endRow: 29,
              startColumn: 0,
              endColumn: 0,
              elementId: label.id,
            },
          ],
        },
      },
    };
    const layout = paginate(report, {}, context);
    expect(layout.pages).toHaveLength(3);
    const fragments = layout.pages.flatMap((p) =>
      p.items.filter((i) => i.elementId === label.id),
    );
    expect(fragments).toHaveLength(3);
    expect(fragments.map((i) => i.lines.join(''))).toEqual([
      '固定标签',
      '固定标签',
      '固定标签',
    ]);
    expect(fragments[0]?.fragmentStartRow).toBe(0);
    expect(fragments.at(-1)?.fragmentEndRow).toBe(29);
    for (const item of fragments)
      expect((requiredValue(item.fragmentEndRow) + 1) % 2).toBe(0);
  });
});
