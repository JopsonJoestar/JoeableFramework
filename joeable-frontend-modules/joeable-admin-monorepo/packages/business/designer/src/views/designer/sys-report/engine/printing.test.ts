import type {
  ExpandedReport,
  ReportPagination,
} from '../../../../api/designer/sys-report/model';

import { describe, expect, it } from 'vitest';

import { selectedCell, shiftReportObjects } from './grid';
import { paginate } from './layout';
import { newSheet } from './model';
import { requiredValue } from './required-value';

import '../sys-report-test-locale';

const context = {
  font: '',
  measureText: (text: string) => ({ width: text.length * 6 }),
} as CanvasRenderingContext2D;
function fixture(endRow = 2) {
  const sheet = newSheet();
  const metadata: ReportPagination = {
    range: { startRow: 0, endRow, startColumn: 0, endColumn: 1 },
    blocks: [],
    breakBeforeRows: [],
    footerStartRow: null,
  };
  const report: ExpandedReport = {
    runId: 'run',
    sysReportId: 'report',
    version: 0,
    reportName: '单据',
    sheets: [sheet],
    pagination: { [sheet.sysReportSheetId]: metadata },
  };
  return { sheet, metadata, report };
}
describe('核心打印分页', () => {
  it('按可信范围裁剪尾部，保持中间留白及物理尺寸', () => {
    const { sheet, report } = fixture();
    selectedCell(sheet, 2, 1).value = false;
    const pages = paginate(report, {}, context).pages;
    expect(pages).toHaveLength(1);
    expect(requiredValue(pages[0]).items[0]).toMatchObject({
      x: 25,
      y: 24,
      width: 15,
      lines: ['false'],
    });
    expect(sheet.rowCount).toBe(40);
  });
  it('末页表尾固定底部，完整记录移至新页且表头重复', () => {
    const { sheet, metadata, report } = fixture(6);
    sheet.print.height = 65;
    sheet.print.repeatHeaderRows = 1;
    metadata.footerStartRow = 6;
    metadata.blocks = [
      { startRow: 1, endRow: 2, startColumn: 0, endColumn: 1 },
      { startRow: 3, endRow: 4, startColumn: 0, endColumn: 1 },
    ];
    for (let r = 0; r <= 6; r++) selectedCell(sheet, r, 0).value = String(r);
    const pages = paginate(report, {}, context).pages;
    expect(pages.length).toBeGreaterThan(1);
    const footer = requiredValue(
      requiredValue(pages.at(-1)).items.find((i) => i.lines[0] === '6'),
    );
    expect(footer.y).toBe(48);
    expect(
      pages.flatMap((p) => p.items).filter((i) => i.lines[0] === '6'),
    ).toHaveLength(1);
    for (const [a, b] of [
      [1, 2],
      [3, 4],
    ])
      expect(
        pages.some(
          (p) =>
            p.items.some((i) => i.lines[0] === String(a)) &&
            p.items.some((i) => i.lines[0] === String(b)),
        ),
      ).toBe(true);
  });
  it('手动与分组分页不产生首行或重复空页', () => {
    const { sheet, metadata, report } = fixture(3);
    metadata.breakBeforeRows = [0, 2, 2];
    for (let r = 0; r < 4; r++) selectedCell(sheet, r, 0).value = r;
    const pages = paginate(report, {}, context).pages;
    expect(pages).toHaveLength(2);
    expect(requiredValue(requiredValue(pages[1]).items[0]).lines).toEqual([
      '2',
    ]);
  });
  it('空工作表跳过，纯背景仅一页，整份为空时明确拒绝', () => {
    const { sheet, metadata, report } = fixture();
    metadata.range = null;
    expect(() => paginate(report, {}, context)).toThrow('没有可打印内容');
    sheet.print.backgroundFileId = 'image';
    expect(paginate(report, {}, context).pages).toHaveLength(1);
    sheet.print.printBackgroundImage = false;
    expect(() => paginate(report, {}, context)).toThrow('没有可打印内容');
  });
  it('居中与横向分段保留对应列的末页表尾', () => {
    const { sheet, metadata, report } = fixture(2);
    sheet.print.centerHorizontally = true;
    selectedCell(sheet, 0, 0).value = 0;
    expect(
      requiredValue(
        requiredValue(paginate(report, {}, context).pages[0]).items[0],
      ).x,
    ).toBe(90);
    sheet.print.width = 40;
    sheet.print.fitWidth = false;
    metadata.footerStartRow = 2;
    selectedCell(sheet, 2, 0).value = '左签字';
    selectedCell(sheet, 2, 1).value = '右签字';
    expect(paginate(report, {}, context).pages).toHaveLength(2);
  });
  it('超高记录明确拒绝；打印选区与分页点随插删移动', () => {
    const { sheet, metadata, report } = fixture(3);
    metadata.blocks = [
      { startRow: 0, endRow: 3, startColumn: 0, endColumn: 1 },
    ];
    sheet.rowHeights[0] = 300;
    expect(() => paginate(report, {}, context)).toThrow(
      `工作表「${sheet.sheetName}」行 1–4 超过一页`,
    );
    sheet.print.rangeMode = 'MANUAL';
    sheet.print.range = {
      startRow: 2,
      endRow: 8,
      startColumn: 0,
      endColumn: 11,
    };
    sheet.print.fixedFooter = {
      startRow: 8,
      endRow: 8,
      startColumn: 0,
      endColumn: 11,
    };
    sheet.print.pageBreakBeforeRows = [5];
    shiftReportObjects(sheet, 'row', 4, 2);
    expect(sheet.print.range.endRow).toBe(10);
    expect(sheet.print.fixedFooter.startRow).toBe(10);
    expect(sheet.print.pageBreakBeforeRows).toEqual([7]);
    expect(() => shiftReportObjects(sheet, 'row', 10, -1)).toThrow('固定表尾');
  });
});
