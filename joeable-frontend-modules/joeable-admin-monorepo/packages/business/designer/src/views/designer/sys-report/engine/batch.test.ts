import type { BatchRequest } from './batch';

import { describe, expect, it } from 'vitest';

import { batchRange, generateFields } from './batch';
import { batchEstimate, fitWidths } from './batch-layout';
import { newDataset } from './datasets';
import { inspectDetail } from './detail';
import { changeDetail } from './detail-edit';
import { fitLabel, rangeAddress, sameRange, selectedCell } from './grid';
import { newId, newReport, newSheet, ReportHistory } from './model';
import {
  checkStaticText,
  diagnosePrint,
  proposePrintFix,
} from './print-diagnostics';
import { requiredValue } from './required-value';

import '../sys-report-test-locale';
function fixture(count = 10) {
  const d = newReport();
  const sheet = requiredValue(d.sheets[0]);
  const ds = newDataset(d, 'json');
  ds.fields = Array.from({ length: count }, (_, i) => ({
    sysReportDatasetFieldId: newId(),
    fieldCode: `key${i}`,
    fieldName: `商品${i}`,
    dataType: 'DECIMAL',
    format: { pattern: '0.0000' },
  }));
  d.datasets.push(ds);
  const request: BatchRequest = {
    datasetId: ds.sysReportDatasetId,
    sheetId: sheet.sysReportSheetId,
    start: 'A5',
    headers: true,
    detail: true,
    autoWidth: true,
    border: true,
    serial: false,
    fields: ds.fields
      .map((f) => ({ id: f.sysReportDatasetFieldId, width: 23 }))
      .toReversed(),
  };
  return { d, sheet, ds, request };
}
describe('批量制表', () => {
  it('纸宽估算计入留白与手动范围，横向及适配只在确认后写入', () => {
    const { sheet, d, request } = fixture();
    for (const f of request.fields) f.width = 32;
    const info = batchEstimate(sheet, request, batchRange(request));
    expect(info).toMatchObject({
      available: 190,
      detail: 320,
      scale: 190 / 320,
    });
    expect(fitWidths(info.widths, info.room)).toEqual(
      Array.from({ length: 10 }, () => 19),
    );
    request.start = 'B5';
    request.rotate = true;
    const rotated = batchEstimate(sheet, request, batchRange(request));
    expect(rotated.room).toBe(262);
    expect(generateFields(d, request).sheet.print.width).toBe(297);
    expect(sheet.print.width).toBe(210);
    sheet.print.rangeMode = 'MANUAL';
    sheet.print.range = {
      startRow: 0,
      endRow: 8,
      startColumn: 0,
      endColumn: 5,
    };
    expect(batchEstimate(sheet, request, batchRange(request))).toMatchObject({
      outside: true,
      canFit: false,
    });
    expect(() => generateFields(d, request)).toThrow('截断');
  });
  it('设计标签省略不切断字符，合并判断忽略成员顺序', () => {
    expect(fitLabel('货品名称', 3, (s) => s.length)).toBe('货品…');
    expect(
      sameRange(
        { startRow: 1, endRow: 2, startColumn: 3, endColumn: 4 },
        { endColumn: 4, startColumn: 3, startRow: 1, endRow: 2 },
      ),
    ).toBe(true);
  });
  it('调整明细顺序、标题、样式、增删列，原字段和区域保留 ID 且一次撤销', () => {
    const { d, request } = fixture(5);
    const append = requiredValue(request.fields.pop());
    const sheet = generateFields(d, request).sheet;
    d.sheets[0] = sheet;
    const original = structuredClone(d);
    const history = new ReportHistory(d, true);
    const region = requiredValue(sheet.regions[0]);
    const item = inspectDetail(d, sheet, region.id).request;
    item.fields.reverse();
    item.fields.pop();
    item.fields.push(append);
    requiredValue(item.fields[0]).title = '新标题';
    item.align = 'right';
    item.numericFormat = '0.00';
    const previous = requiredValue(
      sheet.cells.find(
        (c) => c.binding?.fieldId === requiredValue(item.fields[0]).id,
      ),
    );
    const result = generateFields(d, item);
    const changed = { ...d, sheets: [result.sheet] };
    expect(d).toEqual(original);
    expect(result.sheet.regions[0]?.id).toBe(region.id);
    expect(result.sheet.cells[0]?.value).toBe('新标题');
    expect(result.sheet.cells[1]).toMatchObject({
      id: previous.id,
      column: 0,
      style: { align: 'right', format: '0.00' },
    });
    expect(result.sheet.cells.at(-1)?.binding?.fieldId).toBe(append.id);
    history.commit(changed);
    expect(history.undo()).toEqual(d);
    expect(history.canUndo).toBe(false);
    expect(history.redo()).toEqual(changed);
  });
  it('不明确的标题不参与自动维护，整块无标题的绑定行仍可调整', () => {
    const { d, request } = fixture(3);
    const sheet = generateFields(d, request).sheet;
    const id = requiredValue(sheet.regions[0]).id;
    d.sheets[0] = sheet;
    requiredValue(sheet.cells[0]).style.bold = false;
    expect(() => inspectDetail(d, sheet, id)).toThrow(/表头.*A5/);
    sheet.cells = sheet.cells.filter((c) => c.row === 5);
    expect(inspectDetail(d, sheet, id).request.headers).toBe(false);
    sheet.merges.push({ startRow: 5, endRow: 5, startColumn: 1, endColumn: 2 });
    expect(() => inspectDetail(d, sheet, id)).toThrow(/冲突.*B6/);
  });
  it('禁止修改存在其他引用或覆盖图层的明细区域', () => {
    const { d, request } = fixture(3);
    const sheet = generateFields(d, request).sheet;
    d.sheets[0] = sheet;
    const edit = inspectDetail(
      d,
      sheet,
      requiredValue(sheet.regions[0]).id,
    ).request;
    const other = newSheet('汇总');
    d.sheets.push(other);
    selectedCell(other, 0, 0).expression =
      `cells['${requiredValue(sheet.cells[1]).id}']`;
    expect(() => generateFields(d, edit)).toThrow(/引用.*A6/);
    other.cells = [];
    sheet.layers.push({
      id: newId(),
      type: 'TEXT',
      anchorRow: 3,
      anchorColumn: 0,
      offsetX: 0,
      offsetY: 0,
      height: 12,
      width: 12,
      chartType: 'bar',
      barcodeFormat: 'QR_CODE',
      zIndex: 1,
      chartData: [],
    });
    expect(() => generateFields(d, edit)).toThrow(/图层.*A4/);
  });
  it.each([10, 50, 100])('一次生成 %i 个字段并完整撤销和重做', (count) => {
    const { d, sheet, request } = fixture(count);
    const history = new ReportHistory(d, true);
    const result = generateFields(d, request);
    expect(sheet.cells).toHaveLength(0);
    expect(result.sheet.cells).toHaveLength(count * 2);
    expect(result.sheet.cells[0]?.value).toBe(`商品${count - 1}`);
    expect(result.sheet.cells[1]?.binding?.fieldId).toBe(request.fields[0]?.id);
    expect(result.sheet.cells.every((c) => c.style.border)).toBe(true);
    expect(result.sheet.columnWidths[count - 1]).toBe(23);
    expect(result.sheet.regions[0]).toMatchObject({
      type: 'DETAIL',
      direction: 'ROWS',
      startRow: 5,
      endRow: 5,
      endColumn: count - 1,
    });
    const next = { ...d, sheets: [result.sheet] };
    history.commit(next);
    expect(history.undo()).toEqual(d);
    expect(history.canUndo).toBe(false);
    expect(history.redo()).toEqual(next);
  });
  it('仅插入字段保留原样式与稳定 ID，扩展网格不产生循环', () => {
    const { d, sheet, request } = fixture();
    const old = selectedCell(sheet, 39, 6);
    old.style.format = '0.00';
    const result = generateFields(d, {
      ...request,
      start: 'G40',
      headers: false,
      detail: false,
      border: false,
      autoWidth: false,
    });
    expect(rangeAddress(result.range)).toBe('G40:P40');
    expect(result.sheet.cells[0]).toMatchObject({
      id: old.id,
      style: { format: '0.00' },
    });
    expect(result.sheet.regions).toEqual([]);
    expect(result.sheet.columnCount).toBe(16);
    expect(sheet.columnCount).toBe(12);
  });
  it('序号使用现有行号表达式并计入扩展区域', () => {
    const { d, request } = fixture();
    const { sheet, range } = generateFields(d, {
      ...request,
      start: 'B40',
      serial: true,
    });
    expect(sheet.cells[1]?.expression).toBe('ROWNO()');
    expect(rangeAddress(range)).toBe('B40:L41');
    expect(sheet.rowCount).toBe(41);
  });
  it('展示全部冲突位置，失败不写入原表', () => {
    const { d, sheet, request } = fixture();
    selectedCell(sheet, 4, 0).value = 0;
    const c = selectedCell(sheet, 4, 2);
    selectedCell(sheet, 8, 0).expression = `cells['${c.id}']`;
    sheet.merges.push({ startRow: 5, endRow: 5, startColumn: 4, endColumn: 5 });
    const original = JSON.stringify(d);
    expect(() => generateFields(d, request)).toThrow(/E6:F6.*A5.*C5/);
    expect(JSON.stringify(d)).toBe(original);
  });
  it('保留跨表表达式、行隐藏条件和交互关联的所有冲突位置', () => {
    const { d, sheet, request } = fixture();
    const a = selectedCell(sheet, 4, 0);
    const b = selectedCell(sheet, 5, 1);
    const c = selectedCell(sheet, 5, 2);
    const other = newSheet('其他');
    d.sheets.push(other);
    selectedCell(other, 0, 0).expression = `cells['${a.id}']`;
    sheet.rowHiddenExpressions = { 8: `cells['${b.id}'] > 0` };
    d.links.push({
      sysReportLinkId: newId(),
      linkName: '详情',
      linkType: 'URL',
      sourceKey: c.id,
      config: {},
    });
    expect(() => generateFields(d, request)).toThrow(
      /引用 A5.*引用 B6.*引用 C6/,
    );
    expect(sheet.cells).toHaveLength(3);
  });
  it('限制行列、跨表总数、重复字段和同级明细行冲突', () => {
    const { d, request, sheet } = fixture();
    for (const start of ['A10000', 'GR1', 'XFD3'])
      expect(() => generateFields(d, { ...request, start })).toThrow(/.+/);
    expect(() =>
      generateFields(d, {
        ...request,
        fields: [...request.fields, ...request.fields],
      }),
    ).toThrow(/重复/);
    d.sheets[0] = generateFields(d, request).sheet;
    expect(() => generateFields(d, { ...request, start: 'K5' })).toThrow(
      /区域/,
    );
    const other = newSheet('其他');
    d.sheets = [sheet, other];
    other.cells.length = 19_990;
    expect(() => generateFields(d, request)).toThrow(/20000/);
  });
});

describe('打印排版诊断', () => {
  it('实际十列样本仅合计一次 K、L 额外宽度，表尾和范围一起调整且可撤销', () => {
    const { d, request } = fixture();
    request.fields.forEach((f, i) => (f.width = i === 1 ? 22 : 32));
    const result = generateFields(d, request);
    const s = result.sheet;
    d.sheets = [s];
    expect(Math.round(diagnosePrint(s).scale * 100)).toBe(61);
    const rotated = proposePrintFix(d, s, { kind: 'rotate' });
    expect(Math.round(rotated.after.scale * 100)).toBe(89);
    const fit = proposePrintFix(d, s, {
      kind: 'fit',
      id: requiredValue(s.regions[0]).id,
    });
    expect(fit.after.total).toBeCloseTo(189.94);
    expect(fit.after.scale).toBe(1);
    const sheet = fit.next;
    d.sheets = [sheet];
    selectedCell(sheet, 6, 0).value = '末页签收';
    sheet.print.fixedFooter = {
      startRow: 6,
      endRow: 6,
      startColumn: 0,
      endColumn: 11,
    };
    sheet.print.repeatHeaderRows = 5;
    const before = diagnosePrint(sheet);
    expect(before.total).toBeCloseTo(219.94);
    expect(before.status).toBe('打印 86%');
    expect(before.findings.map((f) => f.reason).join(' ')).toContain(
      'K～L 列共占 30 mm',
    );
    const history = new ReportHistory(d, true);
    const { next, after } = proposePrintFix(d, sheet, { kind: 'trim' });
    expect(requiredValue(next.print.fixedFooter).endColumn).toBe(9);
    expect(rangeAddress(requiredValue(next.print.range))).toBe('A1:J7');
    expect(after.scale).toBe(1);
    expect(next.cells).toEqual(sheet.cells);
    history.commit({ ...d, sheets: [next] });
    expect(history.undo()).toEqual(d);
    expect(requiredValue(history.redo().sheets[0]).print).toEqual(next.print);
  });
  it('主动缩放、关闭适配、空表、空值绑定和隐藏列分别处理', () => {
    const { sheet: s } = fixture();
    expect(diagnosePrint(s).blank).toBe(true);
    s.print.scale = 0.8;
    selectedCell(s, 1, 1).value = 0;
    expect(diagnosePrint(s)).toMatchObject({
      total: 30,
      shrunk: false,
      scale: 0.8,
    });
    s.columnWidths[1] = 300;
    s.print.fitWidth = false;
    expect(diagnosePrint(s)).toMatchObject({ split: true, scale: 0.8 });
    s.hiddenColumns = { 1: true };
    expect(diagnosePrint(s).blank).toBe(true);
    selectedCell(s, 3, 0).value = '保留';
    expect(diagnosePrint(s).total).toBe(15);
    s.hiddenColumns = {};
    s.print.fitWidth = true;
    selectedCell(s, 1, 1).value = false;
    expect(diagnosePrint(s).status).toContain('文字可能过小');
  });
  it('保护边框、图层、合并、指定留白、套打及遗漏内容', () => {
    const { d, request } = fixture();
    const s = generateFields(d, request).sheet;
    s.print.fixedFooter = {
      startRow: 9,
      endRow: 9,
      startColumn: 0,
      endColumn: 11,
    };
    s.print.backgroundFileId = 'form';
    expect(diagnosePrint(s).trim).toBeUndefined();
    delete s.print.backgroundFileId;
    selectedCell(s, 9, 11).style.border = true;
    const report = diagnosePrint(s);
    expect(report.trim).toBeUndefined();
    expect(report.findings.some((x) => x.title.includes('边框'))).toBe(true);
    s.layers.push({
      id: 'layer',
      anchorRow: 0,
      anchorColumn: 9,
      offsetX: 0,
      offsetY: 0,
      width: 43,
      height: 6,
      type: 'TEXT',
      zIndex: 0,
      barcodeFormat: 'CODE_128',
      chartType: 'bar',
      chartData: [],
    });
    s.merges.push({ startRow: 2, endRow: 2, startColumn: 0, endColumn: 11 });
    expect(diagnosePrint(s).findings.some((f) => f.layerId === 'layer')).toBe(
      true,
    );
    expect(
      diagnosePrint(s).findings.some((f) => f.title.includes('合并')),
    ).toBe(true);
    s.print.rangeMode = 'MANUAL';
    s.print.range = { startRow: 0, endRow: 9, startColumn: 0, endColumn: 9 };
    expect(diagnosePrint(s).omitted).toBeGreaterThan(0);
    expect(diagnosePrint(s).trim).toBeUndefined();
  });
});

describe('画布明细命令', () => {
  it('只调整字段和表头，列宽、序号与上下单据保持原位', () => {
    const { d, request } = fixture(4);
    request.serial = true;
    const s = generateFields(d, request).sheet;
    d.sheets = [s];
    s.columnWidths[1] = 52;
    selectedCell(s, 0, 1).value = '标题';
    selectedCell(s, 7, 2).value = '签字';
    const item = selectedCell(s, 5, 4);
    item.style.format = '0.000';
    item.style.align = 'right';
    const id = requiredValue(s.regions[0]).id;
    const { next } = requiredValue(
      changeDetail(d, s, id, { type: 'move', index: 3, to: 1 }),
    );
    expect(next.columnWidths).toEqual(s.columnWidths);
    expect(selectedCell(next, 5, 2)).toEqual({ ...item, column: 2 });
    expect(selectedCell(next, 4, 2).id).toBe(selectedCell(s, 4, 4).id);
    expect(selectedCell(next, 0, 1).value).toBe('标题');
    expect(selectedCell(next, 7, 2).value).toBe('签字');
    expect(selectedCell(next, 5, 0).expression).toBe('ROWNO()');
    expect(
      requiredValue(
        changeDetail(d, s, id, { type: 'width', index: 1, width: 30 }),
      ).confirm,
    ).toContain('C8');
    expect(
      changeDetail(d, s, id, { type: 'move', index: 0, to: 0 }),
    ).toBeUndefined();
    expect(() =>
      changeDetail(d, s, id, { type: 'width', index: 0, width: 501 }),
    ).toThrow(/列宽/);
    expect(s.columnWidths[1]).toBe(52);
  });
  it('插入继承样式，移除不删物理列，替换保留单元格 ID，合计引用受保护', () => {
    const { d, request } = fixture(4);
    const fieldId = requiredValue(request.fields.pop()).id;
    const s = generateFields(d, request).sheet;
    d.sheets = [s];
    const id = requiredValue(s.regions[0]).id;
    const insert = {
      type: 'insert' as const,
      index: 1,
      fieldId,
      datasetId: request.datasetId,
    };
    selectedCell(s, 5, 0).style.background = '#eeffff';
    const { next } = requiredValue(changeDetail(d, s, id, insert));
    expect(selectedCell(next, 5, 1).style.background).toBe('#eeffff');
    expect(selectedCell(next, 5, 1).binding?.fieldId).toBe(fieldId);
    expect(next.regions[0]?.endColumn).toBe(3);
    expect(next.columnCount).toBe(s.columnCount);
    expect(
      requiredValue(
        changeDetail({ ...d, sheets: [next] }, next, id, {
          type: 'remove',
          index: 1,
        }),
      ).next.cells,
    ).toEqual(s.cells);
    const replace = requiredValue(
      changeDetail(d, s, id, {
        type: 'replace',
        index: 0,
        fieldId,
      }),
    );
    expect(selectedCell(replace.next, 5, 0).id).toBe(selectedCell(s, 5, 0).id);
    expect(() =>
      changeDetail(d, s, id, { ...insert, datasetId: 'other' }),
    ).toThrow(/同一/);
    selectedCell(s, 8, 0).expression =
      `SUM(data.${requiredValue(d.datasets[0]).datasetCode}.key3)`;
    expect(() => changeDetail(d, s, id, { type: 'remove', index: 0 })).toThrow(
      /A9/,
    );
    selectedCell(s, 5, 3).value = '外部';
    expect(() => changeDetail(d, s, id, insert)).toThrow(/D6/);
  });
});

describe('排版边界与明细保护', () => {
  it('从非首列开始、显式留白、自动尾部和无效边框分别判断', () => {
    const s = newSheet('签单');
    const title = selectedCell(s, 0, 2);
    title.value = '交接单';
    const e = selectedCell(s, 3, 9);
    e.style.borders = {};
    expect(diagnosePrint(s).total).toBe(45);
    expect(
      diagnosePrint(s).findings.some((f) => f.reason.includes('30 mm')),
    ).toBe(true);
    s.print.rangeMode = 'MANUAL';
    s.print.range = { startRow: 0, startColumn: 0, endRow: 5, endColumn: 10 };
    const info = diagnosePrint(s);
    expect(info.trim).toBeUndefined();
    expect(info.total).toBe(165);
    expect(info.findings.map((x) => x.title)).toContain('指定范围底部留白');
    title.style.wrap = false;
    const ctx = {
      font: '',
      fontKerning: '',
      measureText: () => ({ width: 132 }),
    };
    expect(checkStaticText(s, info, ctx)[0]?.reason).toContain('C1');
    title.style.wrap = true;
    expect(checkStaticText(s, info, ctx)).toHaveLength(0);
  });
  it('固定表尾高度不足仅提示纵向空间，不归因于缩放', () => {
    const s = newSheet('末页');
    selectedCell(s, 0, 0).value = '内容';
    s.print.fixedFooter = {
      startRow: 2,
      endRow: 2,
      startColumn: 0,
      endColumn: 11,
    };
    s.rowHeights[2] = 280;
    expect(diagnosePrint(s)).toMatchObject({
      footerCrowded: true,
      shrunk: false,
    });
  });
  it('移除后剩余列宽估算与应用结果一致，保留序号列宽及其他格式', () => {
    const { d, request } = fixture(9);
    request.serial = true;
    const s = generateFields(d, request).sheet;
    d.sheets = [s];
    const id = requiredValue(s.regions[0]).id;
    const fit = requiredValue(changeDetail(d, s, id, { type: 'fit' }));
    expect(fit.next.columnWidths[0]).toBe(s.columnWidths[0]);
    expect(diagnosePrint(fit.next).scale).toBe(1);
    const draft = inspectDetail(d, s, id).request;
    draft.fields.pop();
    const estimate = batchEstimate(s, draft, batchRange(draft));
    expect(estimate.total).toBe(
      diagnosePrint(generateFields(d, draft).sheet).total,
    );
    const result = requiredValue(
      changeDetail(d, s, id, {
        type: 'style',
        index: 1,
        style: { format: '0.00', align: 'right' },
      }),
    );
    expect(selectedCell(result.next, 5, 2).style).toMatchObject({
      format: '0.00',
      align: 'right',
    });
    expect(selectedCell(s, 5, 2).style.format).not.toBe('0.00');
  });
  it('无表头区域可调整，但不能移除最后一列或在隐藏列插入', () => {
    const { d, request } = fixture(2);
    const field = requiredValue(request.fields.pop());
    request.headers = false;
    const s = generateFields(d, request).sheet;
    d.sheets = [s];
    const id = requiredValue(s.regions[0]).id;
    expect(() => changeDetail(d, s, id, { type: 'remove', index: 0 })).toThrow(
      /保留/,
    );
    s.hiddenColumns = { 1: true };
    expect(() =>
      changeDetail(d, s, id, {
        type: 'insert',
        index: 1,
        fieldId: field.id,
        datasetId: request.datasetId,
      }),
    ).toThrow(/隐藏/);
  });
});

it('多工作表独立绑定同一字段仍允许排序，不改动另一张表', () => {
  const { d, request } = fixture(3);
  const s = generateFields(d, request).sheet;
  const other = newSheet('副本');
  d.sheets = [s, other];
  const repeated = generateFields(d, {
    ...request,
    sheetId: other.sysReportSheetId,
  }).sheet;
  d.sheets[1] = repeated;
  const before = structuredClone(repeated);
  const result = requiredValue(
    changeDetail(d, s, requiredValue(s.regions[0]).id, {
      type: 'move',
      index: 0,
      to: 1,
    }),
  );
  expect(selectedCell(result.next, 5, 1).binding?.fieldId).toBe(
    requiredValue(request.fields[0]).id,
  );
  expect(d.sheets[1]).toEqual(before);
  selectedCell(repeated, 9, 3).expression =
    `SUM(data.${requiredValue(d.datasets[0]).datasetCode}.key2)`;
  expect(() =>
    changeDetail(d, s, requiredValue(s.regions[0]).id, {
      type: 'move',
      index: 0,
      to: 1,
    }),
  ).toThrow(/副本.*D10/);
});
