import { describe, expect, it } from 'vitest';

import { fontStack, modelFont } from './fonts';
import {
  adjustDecimals,
  formatText,
  numberFormats,
  numberFormatState,
} from './formats';
import { fromGrid, selectedCell, toGrid } from './grid';
import { newSheet } from './model';
import { requiredValue } from './required-value';

import '../sys-report-test-locale';
describe('字体与内置显示格式', () => {
  it('位数变化保留格式类别，常规与复杂格式不伪报固定小数位', () => {
    for (const pattern of ['0.00', '#,##0.00', '0.00%', "'¥'#,##0.00"]) {
      expect(numberFormatState(adjustDecimals(pattern, 1))).toMatchObject({
        value: pattern,
        decimals: 3,
      });
      expect(numberFormatState(adjustDecimals(pattern, -2))).toMatchObject({
        value: pattern,
        decimals: 0,
      });
    }
    expect(numberFormatState('').decimals).toBeNull();
    expect(numberFormatState('0.##')).toMatchObject({
      value: 'custom',
      decimals: undefined,
    });
    expect(numberFormatState('date:yyyy-MM-dd').decimals).toBeUndefined();
    expect(adjustDecimals('0.0000000000000000', 1)).toBe('0.0000000000000000');
  });
  it('保持金额精度、HALF_EVEN 与科学计数边界', () => {
    const cases = [
      ['1234.565', "'¥'#,##0.00", '¥1,234.56'],
      ['-1234.565', "'$'#,##0.00", '-$1,234.56'],
      ['9007199254740993.125', '#,##0.00', '9,007,199,254,740,993.12'],
      ['0.005', "'€'#,##0.00", '€0.00'],
      ['1.5', '0', '2'],
      ['2.5', '0', '2'],
      ['0.12345', '0.00%', '12.34%'],
      ['-0.0001', '0.00', '-0.00'],
      ['123456', '0.00E0', '1.23E5'],
      ['0.00123456', '0.00E0', '1.23E-3'],
      ['9999', '0.00E0', '1.00E4'],
      ['0', '0.00E0', '0.00E0'],
    ];
    for (const [value, pattern, expected] of cases)
      expect(formatText(requiredValue(value), pattern)).toBe(expected);
  });
  it('格式化日期、独立时间及午夜，保留自定义格式入口', () => {
    expect(formatText('2026-10-15', 'date:yyyy年MM月dd日')).toBe(
      '2026年10月15日',
    );
    expect(formatText('10:11', 'date:HH:mm:ss')).toBe('10:11:00');
    expect(formatText('2026-10-15T10:11:12.123', 'date:HH:mm:ss')).toBe(
      '10:11:12',
    );
    expect(formatText('2026-10-15', 'date:yyyy-MM-dd HH:mm:ss')).toBe(
      '2026-10-15 00:00:00',
    );
    expect(formatText('原文', '0.00')).toBe('原文');
    expect(formatText('1.234', '0.000')).toBe('1.234');
    expect(numberFormats.at(-1)?.value).toBe('custom');
  });
  it('网格读写保留所选字体及原始内容', () => {
    const sheet = newSheet();
    const cell = selectedCell(sheet, 0, 0);
    cell.value = '1234.565';
    cell.style.fontFamily = 'Times New Roman';
    cell.style.format = "'¥'#,##0.00";
    const data = toGrid(sheet);
    expect(data.styles[0]?.font?.name).toBe(fontStack('Times New Roman'));
    expect(modelFont(fontStack('Times New Roman'))).toBe('Times New Roman');
    const roundTrip = fromGrid(data, sheet);
    expect(roundTrip.cells[0]?.style.fontFamily).toBe('Times New Roman');
    expect(roundTrip.cells[0]?.value).toBe('1234.565');
  });
});
