import { describe, expect, it } from 'vitest';

import { selectedCell } from './grid';
import { bindingResolved, issueLabel, reportIssue } from './issues';
import { defaultStyle, newReport } from './model';
import { validatePrintSettings } from './paper';
import { requiredValue } from './required-value';

import '../sys-report-test-locale';

describe('报表错误定位', () => {
  it('无关修改不能清除失效绑定，解除后重新检查通过', () => {
    const d = newReport();
    const sheet = requiredValue(d.sheets[0]);
    const invalid = {
      section: 'cell',
      sheetId: sheet.sysReportSheetId,
      field: 'binding',
      objectId: 'old',
      row: 6,
      column: 3,
    };
    sheet.cells.push({
      row: 6,
      column: 3,
      id: 'old',
      style: defaultStyle(),
      conditions: [],
      value: '',
      binding: { datasetId: 'deleted', fieldId: 'oldField' },
    });
    selectedCell(sheet, 0, 0).value = '修改其他格';
    expect(bindingResolved(d, invalid)).toBe(false);
    requiredValue(sheet.cells[0]).binding = null;
    expect(bindingResolved(d, invalid)).toBe(true);
  });
  it('按结构化下标定位，不根据提示内容猜测位置', () => {
    const d = newReport();
    const data = {
      sheetId: requiredValue(d.sheets[0]).sysReportSheetId,
      section: 'cell',
      field: 'binding',
      row: 6,
      column: 3,
      message: '打印或分页异常',
    };
    expect(issueLabel(d, requiredValue(reportIssue({ data })))).toBe(
      'Sheet1 · D7',
    );
    expect(reportIssue({ data: { code: 4022, data } })).toMatchObject(data);
    expect(reportIssue(new Error(data.message))).toBeUndefined();
    expect(reportIssue({ data: { section: 'unknown' } })).toBeUndefined();
    expect(reportIssue({ data: { ...data, row: -1 } })?.row).toBeUndefined();
  });
  it('本地分页错误与后端共用工作表和分组', () => {
    const s = requiredValue(newReport().sheets[0]);
    s.print.pageBreakBeforeRows = [1000];
    let thrown: unknown;
    try {
      validatePrintSettings(s);
    } catch (error) {
      thrown = error;
    }
    expect(reportIssue(thrown)).toMatchObject({
      sheetId: s.sysReportSheetId,
      section: 'print',
      field: 'pagination',
    });
  });
});
