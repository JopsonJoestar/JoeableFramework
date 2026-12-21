import { describe, expect, it } from 'vitest';

import { fromGrid, selectedCell, toGrid } from './grid';
import { paginate } from './layout';
import { newSheet } from './model';
import {
  paperOptions,
  paperPreset,
  paperPresets,
  paperReference,
} from './paper';
import { requiredValue } from './required-value';

import '../sys-report-test-locale';

describe('纸张与设计态参考范围', () => {
  it('已有合并格同步不产生多余历史，纸型操作可一次撤销', () => {
    const sheet = newSheet();
    selectedCell(sheet, 0, 0).value = '中文';
    sheet.merges.push({ startRow: 0, endRow: 0, startColumn: 0, endColumn: 2 });
    sheet.print.width = 100;
    sheet.print.height = 150;
    expect(JSON.stringify(fromGrid(toGrid(sheet), sheet))).toBe(
      JSON.stringify(sheet),
    );
  });
  it('a4 扣除边距后为 190×277，独立于自动适配纸宽', () => {
    const print = newSheet().print;
    expect(paperReference(print)).toEqual({ width: 190, height: 277 });
    print.fitWidth = false;
    expect(paperReference(print)).toEqual({ width: 190, height: 277 });
    Object.assign(print, {
      marginLeft: 7,
      marginRight: 12,
      marginTop: 3,
      marginBottom: 19,
      scale: 0.5,
    });
    expect(paperReference(print)).toEqual({ width: 382, height: 550 });
    print.scale = 0;
    expect(paperReference(print)).toBeUndefined();
    print.scale = 1;
    print.marginLeft = 210;
    expect(paperReference(print)).toBeUndefined();
  });
  it('兼容横向及历史自定义尺寸，读取不改写打印配置', () => {
    const print = newSheet().print;
    [print.width, print.height] = [print.height, print.width];
    expect(paperPreset(print)?.value).toBe('A4');
    print.width = 300;
    const before = JSON.stringify(print);
    expect(paperPreset(print)).toBeUndefined();
    paperReference(print);
    expect(JSON.stringify(print)).toBe(before);
    print.paper = '旧纸型';
    expect(paperPreset(print)).toBeUndefined();
  });
  it('18 种预设保留精确尺寸，分页不修改纸张或原始值', () => {
    expect(paperPresets).toHaveLength(18);
    expect(new Set(paperPresets.map((p) => p.value)).size).toBe(18);
    expect(JSON.stringify(paperOptions())).not.toContain('收货卡');
    const context = {
      font: '',
      measureText: () => ({ width: 5 }),
    } as unknown as CanvasRenderingContext2D;
    for (const preset of paperPresets) {
      const sheet = newSheet();
      sheet.rowCount = 1;
      sheet.columnCount = 1;
      Object.assign(sheet.print, {
        paper: preset.value,
        width: preset.width,
        height: preset.height,
      });
      selectedCell(sheet, 0, 0).value = '中文';
      const before = JSON.stringify(sheet);
      const layout = paginate(
        {
          runId: 'run',
          sysReportId: 'report',
          reportName: '纸型',
          version: 1,
          sheets: [sheet],
          pagination: Object.fromEntries(
            [sheet].map((sheet) => [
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
      );
      expect(layout.pages).toHaveLength(1);
      expect([
        requiredValue(layout.pages[0]).width,
        requiredValue(layout.pages[0]).height,
      ]).toEqual([preset.width, preset.height]);
      expect(JSON.stringify(sheet)).toBe(before);
    }
    expect(requiredValue(paperPresets.find((p) => p.name === 'A6')).width).toBe(
      105,
    );
    expect(
      requiredValue(paperPresets.find((p) => p.name === '4×6 英寸')).width,
    ).toBe(101.6);
  });
});
