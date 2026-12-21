import type { ExpandedReport } from '../../../../api/designer/sys-report/model';

import { describe, expect, it } from 'vitest';

import {
  address,
  fromGrid,
  locateRange,
  parseAddress,
  rangeAddress,
  selectedCell,
  shiftReportObjects,
  toGrid,
} from './grid';
import { dimensions, paginate, wrapText } from './layout';
import { clone, newId, newReport, newSheet, ReportHistory } from './model';
import { requiredValue } from './required-value';

import '../sys-report-test-locale';
function report() {
  const d = newReport();
  d.sysReportId = newId();
  d.reportCode = 'acceptance';
  d.reportName = '验收报表';
  return d;
}
describe('自有模板模型', () => {
  it('新建报表和新增工作表统一使用12列、15mm列宽并无损重载', () => {
    for (const sheet of [
      requiredValue(newReport().sheets[0]),
      newSheet('Sheet2'),
    ]) {
      expect(sheet.rowCount).toBe(40);
      expect(sheet.columnCount).toBe(12);
      expect(dimensions(sheet).cols).toEqual(
        Array.from({ length: 12 }, () => 15),
      );
      selectedCell(sheet, 0, 11).value = '末列';
      expect(fromGrid(toGrid(sheet), sheet)).toEqual(sheet);
      expect(clone(sheet)).toEqual(sheet);
    }
  });
  it('已有模板保留8列、缺省22mm及自定义列宽', () => {
    const sheet = newSheet();
    sheet.columnCount = 8;
    sheet.columnWidths = { 2: 34 };
    selectedCell(sheet, 0, 7).value = '旧模板';
    const loaded = clone(sheet);
    expect(fromGrid(toGrid(loaded), loaded)).toEqual(sheet);
    expect(dimensions(loaded).cols).toEqual([22, 22, 34, 22, 22, 22, 22, 22]);
  });
  it('中文、样式、绑定、条件、合并和尺寸无损重载', () => {
    const d = report();
    const s = requiredValue(d.sheets[0]);
    const cell = selectedCell(s, 1, 2);
    cell.value = '中文与 123';
    cell.style.bold = true;
    cell.style.background = '#fff000';
    cell.style.format = '#,##0.00';
    cell.conditions.push({ expression: 'value > 0', style: clone(cell.style) });
    s.rowHeights[1] = 12;
    s.columnWidths[2] = 34;
    s.merges.push({ startRow: 1, endRow: 1, startColumn: 2, endColumn: 3 });
    expect(fromGrid(toGrid(s), s)).toEqual(s);
    cell.binding = { datasetId: newId(), fieldId: newId() };
    expect(requiredValue(fromGrid(toGrid(s), s).cells[0]).binding).toEqual(
      cell.binding,
    );
  });
  it('地址框支持逆向范围、合并主格和越界保护', () => {
    const s = newSheet();
    s.rowCount = 100;
    expect(rangeAddress(locateRange(s, 'd100'))).toBe('D100');
    expect(rangeAddress(locateRange(s, ' F20 : a1 '))).toBe('A1:F20');
    s.merges = [locateRange(s, 'C4:E5')];
    expect(rangeAddress(locateRange(s, 'D5'))).toBe('C4:E5');
    for (const v of ['D101', 'A0', 'A2:A5:A9', 'A1:M1', 'ZZ1', 'D:'])
      expect(() => locateRange(s, v)).toThrow(/.+/);
    expect(s.rowCount).toBe(100);
  });
  it('可读字段标签编辑后仍保留稳定绑定', () => {
    const s = requiredValue(report().sheets[0]);
    const c = selectedCell(s, 0, 0);
    c.binding = { datasetId: newId(), fieldId: newId() };
    const labels = { [c.binding.fieldId]: 'items.amount' };
    const grid = toGrid(s, labels);
    expect(
      requiredValue(requiredValue(requiredValue(grid.rows[0]).cells)[0]).text,
    ).toBe('items.amount');
    expect(requiredValue(fromGrid(grid, s, labels).cells[0]).binding).toEqual(
      c.binding,
    );
  });
  it('粘贴复制时生成新 ID 并保留报表绑定；编辑文字解除绑定', () => {
    const d = report();
    const s = requiredValue(d.sheets[0]);
    const cell = selectedCell(s, 0, 0);
    cell.binding = { datasetId: newId(), fieldId: newId() };
    const grid = toGrid(s);
    grid.rows[1] = {
      cells: {
        0: {
          ...requiredValue(requiredValue(requiredValue(grid.rows[0]).cells)[0]),
        },
      },
    };
    const result = fromGrid(grid, s);
    expect(result.cells).toHaveLength(2);
    expect(requiredValue(result.cells[0]).id).not.toEqual(
      requiredValue(result.cells[1]).id,
    );
    expect(requiredValue(result.cells[1]).binding).toEqual(cell.binding);
    requiredValue(requiredValue(requiredValue(grid.rows[0]).cells)[0]).text =
      '新内容';
    expect(requiredValue(fromGrid(grid, s).cells[0]).binding).toBeNull();
  });
  it('统一历史恢复网格、区域、图层与打印设置，并剪除撤销分支', () => {
    const d = report();
    const history = new ReportHistory(d);
    selectedCell(requiredValue(d.sheets[0]), 1, 1).value = '甲';
    requiredValue(d.sheets[0]).print.marginTop = 20;
    history.commit(d);
    expect(requiredValue(history.undo().sheets[0]).cells).toHaveLength(0);
    expect(requiredValue(history.redo().sheets[0]).print.marginTop).toBe(20);
    history.undo();
    const branch = history.value;
    branch.reportName = '分支';
    history.commit(branch);
    expect(history.canRedo).toBe(false);
  });
  it('增删行列同时调整区域与图层，拒绝直接删掉区域', () => {
    const s = requiredValue(report().sheets[0]);
    s.regions.push({
      id: newId(),
      type: 'DETAIL',
      datasetId: newId(),
      startRow: 2,
      endRow: 4,
      startColumn: 0,
      endColumn: 3,
      direction: 'ROWS',
      headerRows: 0,
      footerRows: 0,
      groupFieldIds: [],
      aggregate: 'SUM',
    });
    s.layers.push({
      id: newId(),
      type: 'TEXT',
      anchorRow: 5,
      anchorColumn: 1,
      offsetX: 0,
      offsetY: 0,
      width: 20,
      height: 10,
      chartType: 'bar',
      barcodeFormat: 'QR_CODE',
      zIndex: 0,
      chartData: [],
    });
    shiftReportObjects(s, 'row', 3, 1);
    expect(requiredValue(s.regions[0]).endRow).toBe(5);
    expect(requiredValue(s.layers[0]).anchorRow).toBe(6);
    expect(() => shiftReportObjects(s, 'row', 2, -4)).toThrow('报表区域');
  });
  it('地址转换覆盖 AA 和多位行号', () => {
    expect(parseAddress(address(101, 53))).toEqual([101, 53]);
  });
});
const context = {
  font: '',
  measureText: (text: string) => ({
    width: (text.match(/./gsu)?.length ?? 0) * 6,
  }),
} as CanvasRenderingContext2D;
function expanded(): ExpandedReport {
  const d = report();
  return {
    runId: newId(),
    sysReportId: requiredValue(d.sysReportId),
    version: 0,
    reportName: d.reportName,
    sheets: d.sheets,
    pagination: Object.fromEntries(
      d.sheets.map((sheet) => [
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
  };
}
describe('统一分页', () => {
  it.each([true, false])(
    '默认12列在A4上保持原尺寸并完整纵向分页（适配纸宽=%s）',
    (fitWidth) => {
      const e = expanded();
      const sheet = requiredValue(e.sheets[0]);
      sheet.print.fitWidth = fitWidth;
      for (let column = 0; column < 12; column++)
        selectedCell(sheet, 0, column).value = address(0, column);
      const last = selectedCell(sheet, 39, 11);
      last.value = '末行';
      const layout = paginate(e, {}, context);
      expect(layout.pages).toHaveLength(2);
      for (const page of layout.pages) {
        expect(page).toMatchObject({ width: 210, height: 297, scale: 1 });
        for (const item of page.items) {
          expect(item.width).toBe(15);
          expect(item.height).toBe(7);
          expect(item.x).toBeGreaterThanOrEqual(10);
          expect(item.x + item.width).toBeLessThanOrEqual(200);
          expect(item.y).toBeGreaterThanOrEqual(10);
          expect(item.y + item.height).toBeLessThanOrEqual(287);
        }
      }
      expect(requiredValue(layout.pages[0]).items).toHaveLength(12);
      expect(requiredValue(layout.pages[0]).items[11]).toMatchObject({
        x: 175,
        width: 15,
        lines: ['L1'],
      });
      expect(requiredValue(layout.pages[1]).items).toEqual([
        expect.objectContaining({
          elementId: last.id,
          x: 175,
          y: 10,
          lines: ['末行'],
        }),
      ]);
    },
  );
  it('长文本分行保留空格、中文和全部字符', () => {
    const value = '中文  ABCD\n下一行';
    expect(wrapText(value, 18, (text) => text.length * 6).join('')).toBe(
      value.replaceAll('\n', ''),
    );
  });
  it('物理尺寸独立于显示缩放，跨页重复表头且金额文字不丢失', () => {
    const e = expanded();
    const s = requiredValue(e.sheets[0]);
    s.rowCount = 50;
    s.print.repeatHeaderRows = 1;
    for (let r = 0; r < 50; r++)
      selectedCell(s, r, 0).value = r === 0 ? '中文表头' : `金额 ${r}`;
    const layout = paginate(e, {}, context);
    expect(layout.pages).toHaveLength(2);
    expect(requiredValue(layout.pages[0]).width).toBe(210);
    expect(
      layout.pages.every((p) =>
        p.items.some((i) => i.elementId === requiredValue(s.cells[0]).id),
      ),
    ).toBe(true);
    const ids = new Set(
      layout.pages.flatMap((p) => p.items.map((i) => i.elementId)),
    );
    expect(ids.size).toBe(50);
  });
  it('合并块完整进入单页并拒绝无法容纳的超高行', () => {
    const e = expanded();
    const s = requiredValue(e.sheets[0]);
    s.rowCount = 45;
    s.merges.push({ startRow: 36, endRow: 39, startColumn: 0, endColumn: 1 });
    selectedCell(s, 36, 0).value = '跨行合并';
    const layout = paginate(e, {}, context);
    expect(layout.pages).toHaveLength(2);
    expect(layout.pages.flatMap((p) => p.items)).toHaveLength(1);
    s.rowHeights[36] = 500;
    expect(() => paginate(e, {}, context)).toThrow('超过一页');
  });
  it('宽表可适配纸宽，也可按列分页', () => {
    const e = expanded();
    const s = requiredValue(e.sheets[0]);
    s.rowCount = 1;
    s.columnCount = 20;
    s.columnWidths = {};
    for (let c = 0; c < 20; c++) selectedCell(s, 0, c).value = String(c);
    expect(paginate(e, {}, context).pages).toHaveLength(1);
    s.print.fitWidth = false;
    expect(paginate(e, {}, context).pages).toHaveLength(3);
  });
});
