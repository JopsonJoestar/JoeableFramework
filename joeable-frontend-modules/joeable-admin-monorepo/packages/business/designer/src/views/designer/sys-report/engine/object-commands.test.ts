import { describe, expect, it } from 'vitest';

import { newDataset } from './datasets';
import { selectedCell } from './grid';
import { clone, newReport, ReportHistory } from './model';
import {
  arrangeLayer,
  insertObject,
  layerInfo,
  millimeters,
  newObject,
  objectIssue,
  objectTarget,
  removeObject,
  sheetObjects,
} from './object-commands';
import { diagnosePrint } from './print-diagnostics';
import { requiredValue } from './required-value';

import '../sys-report-test-locale';

function sample() {
  const d = newReport();
  const s = requiredValue(d.sheets[0]);
  const data = newDataset(d, 'json');
  data.datasetName = '商品明细';
  data.fields = [
    {
      sysReportDatasetFieldId: 'name',
      fieldCode: 'name',
      fieldName: '商品名称',
      dataType: 'STRING',
      format: {},
    },
    {
      sysReportDatasetFieldId: 'value',
      fieldCode: 'value',
      fieldName: '销售金额',
      dataType: 'DECIMAL',
      format: {},
    },
  ];
  d.datasets.push(data);
  const range = { startRow: 6, startColumn: 3, endRow: 6, endColumn: 3 };
  return { d, s, data, range };
}
describe('对象创建与维护', () => {
  it('图表配置与撤销历史隔离，同次插入一次提交，未选来源不会默认使用第一个数据集', () => {
    const { d, s, data, range } = sample();
    d.datasets.push(newDataset(d, 'json'));
    const h = new ReportHistory(d, true);
    const before = clone(d);
    const draft = newObject('bar', s, range);
    if (draft.kind !== 'layers') throw new Error('Expected layers draft');
    expect(objectIssue(draft, d, s)?.field).toBe('dataset');
    draft.value.datasetId = data.sysReportDatasetId;
    expect(() => insertObject(draft, d, s)).toThrow('分类字段');
    draft.value.categoryFieldId = 'name';
    draft.value.valueFieldId = 'name';
    expect(() => insertObject(draft, d, s)).toThrow('小数');
    draft.value.valueFieldId = 'value';
    expect(d).toEqual(before);
    expect(h.canUndo).toBe(false);
    insertObject(draft, d, s);
    h.commit(d);
    expect(layerInfo(requiredValue(s.layers[0]), d.datasets)).toMatchObject({
      title: '柱状图',
      value: '销售金额',
      category: '商品名称',
      dataset: '商品明细',
      pending: false,
    });
    expect(h.undo()).toEqual(before);
    expect(h.canUndo).toBe(false);
    newObject('pie', s, range);
    expect(h.redo()).toEqual(d);
  });
  it('重叠同名对象有独立名称和层级，排列不修改坐标，工作表与模板范围分离', () => {
    const { d, s, data, range } = sample();
    for (const zIndex of [2, 2, 9]) {
      const draft = newObject('TEXT', s, range);
      if (draft.kind !== 'layers') throw new Error('Expected layers draft');
      Object.assign(draft.value, { text: '标题', zIndex, offsetX: 0.123456 });
      insertObject(draft, d, s);
    }
    d.links.push(
      {
        sysReportLinkId: 'other',
        linkName: '另一张表',
        sysReportSheetId: 'elsewhere',
        linkType: 'URL',
        config: {},
      },
      {
        sysReportLinkId: 'global',
        linkName: '关联',
        linkType: 'DATASET_RELATION',
        config: { sourceDatasetId: data.sysReportDatasetId },
      },
    );
    const items = sheetObjects(d, s);
    expect(items).toHaveLength(4);
    expect(new Set(items.map((i) => i.label)).size).toBe(4);
    expect(items[0]?.location).toBe('D7');
    const a = requiredValue(s.layers[0]);
    expect(arrangeLayer(s, a.id, 'front')).toBe(true);
    expect(arrangeLayer(s, a.id, 'up')).toBe(false);
    expect(sheetObjects(d, s)[0]?.id).toBe(a.id);
    expect(a.offsetX).toBe(0.123456);
    expect(arrangeLayer(s, a.id, 'down')).toBe(true);
    expect(sheetObjects(d, s)[1]?.id).toBe(a.id);
  });
  it('空格上的链接仅在通过校验后持久化来源，改选其他来源不留下空格', () => {
    const { d, s, range } = sample();
    const url = newObject('URL', s, range);
    if (url.kind !== 'links') throw new Error('Expected links draft');
    expect(() => insertObject(url, d, s)).toThrow('HTTP');
    expect(s.cells).toHaveLength(0);
    url.value.config.url = 'https://example.invalid';
    url.value.sourceKey = selectedCell(s, 1, 2).id;
    insertObject(url, d, s);
    expect(s.cells).toHaveLength(1);
    const drill = newObject('REPORT_DRILL', s, range);
    if (drill.kind !== 'links') throw new Error('Expected links draft');
    drill.value.config.targetReportId = 'a'.repeat(32);
    const h = new ReportHistory(d, true);
    insertObject(drill, d, s);
    expect(s.cells[1]?.id).toBe(drill.value.sourceKey);
    h.commit(d);
    expect(h.undo().sheets[0]?.cells).toHaveLength(1);
    expect(h.redo().links).toHaveLength(2);
  });
  it.each(['DETAIL', 'GROUP', 'CROSSTAB'] as const)(
    '区域 %s 验证配置、重叠及交互依赖',
    (kind) => {
      const { d, s, range, data } = sample();
      const obj = newObject(kind, s, range);
      if (obj.kind !== 'regions') throw new Error('Expected regions draft');
      expect(objectIssue(obj, d, s)?.field).toBe('dataset');
      obj.value.datasetId = data.sysReportDatasetId;
      expect(objectIssue(obj, d, s)?.field).toBe(
        { GROUP: 'group', CROSSTAB: 'row', DETAIL: undefined }[kind],
      );
      if (kind === 'GROUP') {
        obj.value.groupFieldIds = ['name'];
      }
      if (kind === 'CROSSTAB') {
        Object.assign(obj.value, {
          rowFieldId: 'name',
          columnFieldId: 'name',
          valueFieldId: 'value',
        });
      }
      insertObject(obj, d, s);
      expect(() =>
        insertObject(
          newObject('DETAIL', s, range, data.sysReportDatasetId),
          d,
          s,
        ),
      ).toThrow('重叠');
      const url = newObject('URL', s, range, undefined, obj.value.id);
      if (url.kind !== 'links') throw new Error('Expected links draft');
      url.value.config.url = 'https://example.invalid';
      insertObject(url, d, s);
      expect(
        sheetObjects(d, s).find((item) => item.kind === 'links'),
      ).toMatchObject({ sourceId: obj.value.id, location: 'D7' });
      expect(() => removeObject(objectTarget(obj), d, s)).toThrow('交互');
      removeObject(objectTarget(url), d, s);
      removeObject(objectTarget(obj), d, s);
      expect(s.regions).toHaveLength(0);
    },
  );
  it('移动后自动边界扩大，手动范围外提示定位到对应图层', () => {
    const { d, s, range } = sample();
    const draft = newObject('QR_CODE', s, range);
    if (draft.kind !== 'layers') throw new Error('Expected layers draft');
    expect(() => insertObject(draft, d, s)).toThrow('内容');
    draft.value.text = 'test';
    insertObject(draft, d, s);
    const initial = diagnosePrint(s);
    const layer = requiredValue(s.layers[0]);
    layer.offsetX = millimeters(77.7875);
    expect(layer.offsetX).toBe(77.79);
    expect(requiredValue(diagnosePrint(s).range).endColumn).toBeGreaterThan(
      requiredValue(initial.range).endColumn,
    );
    s.print.rangeMode = 'MANUAL';
    s.print.range = range;
    expect(diagnosePrint(s).findings.some((f) => f.layerId === layer.id)).toBe(
      true,
    );
  });
  it('指定打印范围单独记录全部越界图层，不因诊断面板只列四项而漏报，也不把范围内的缩放提醒当越界', () => {
    const { d, s, range } = sample();
    s.print.rangeMode = 'MANUAL';
    s.print.range = { ...range, startColumn: 0, endColumn: 8, endRow: 18 };
    s.columnWidths[0] = 120;
    for (let i = 0; i < 6; i++) {
      const draft = newObject('TEXT', s, range);
      if (draft.kind !== 'layers') throw new Error('Expected layers draft');
      draft.value.text = '标题';
      if (i < 5) draft.value.anchorColumn = 10;
      insertObject(draft, d, s);
    }
    const result = diagnosePrint(s);
    expect(result.omitted).toBe(5);
    expect(result.omittedLayerIds).toEqual(
      new Set(s.layers.slice(0, 5).map((l) => l.id)),
    );
    expect(
      result.findings.some((f) => f.layerId === requiredValue(s.layers[5]).id),
    ).toBe(true);
  });
});
