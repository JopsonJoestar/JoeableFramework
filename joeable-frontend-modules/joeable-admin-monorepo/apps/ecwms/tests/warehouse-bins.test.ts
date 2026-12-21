import { describe, expect, it } from 'vitest';

import {
  generateBins,
  initialRule,
  rangeCount,
  selectedChanges,
  toggleSelection,
  validateChanges,
  validatePreview,
  validateRule,
} from '../src/views/basedata/ware-bin/ware-bin-batch';

const defaults = { warehouseId: 'W', wareZoneId: 'Z', wareBinType: 'SHELF' };
describe('库位批量新增', () => {
  it('按排、列、层生成 400 个库位，保留大小写，删除预览行不重排次序', () => {
    const rule = initialRule();
    rule.prefix = 'aA';
    rule.rows = [1, 5];
    rule.columns = [1, 20];
    rule.layers = [1, 4];
    rule.startPick = 9;
    const bins = generateBins(rule, defaults);
    expect(rangeCount(rule)).toBe(400);
    expect(bins).toHaveLength(400);
    expect(bins[0]).toMatchObject({
      wareBinCode: 'aA01-01-01',
      wareBinName: 'aA01-01-01',
      wareBinBarcode: 'aA01-01-01',
      wareBinColumn: 1,
      wareBinRow: 1,
      wareBinLayer: 1,
      putOrder: 1,
      pickOrder: 9,
    });
    expect(bins.at(-1)).toMatchObject({
      wareBinCode: 'aA05-20-04',
      putOrder: 400,
      pickOrder: 408,
    });
    bins.splice(1, 1);
    expect(bins[3]).toMatchObject({
      wareBinCode: 'aA01-02-01',
      putOrder: 5,
      pickOrder: 13,
    });
    expect(validatePreview(bins)).toBeUndefined();
  });
  it('生成前校验整数范围、单批上限、前缀及次序溢出', () => {
    const rule = initialRule();
    rule.rows = [1, 10];
    rule.columns = [1, 10];
    rule.layers = [1, 10];
    rule.sameBarcode = false;
    const result = generateBins(rule, defaults);
    expect(result).toHaveLength(1000);
    expect(result[0]?.wareBinBarcode).toBeUndefined();
    expect(validatePreview(result)).toBeUndefined();
    expect(validateRule({ ...rule, prefix: 'A-' })).toBe('prefixError');
    expect(validateRule({ ...rule, layers: [3, 1] })).toBe('rangeError');
    expect(validateRule({ ...rule, columns: [0, 1] })).toBe('rangeError');
    expect(validateRule({ ...rule, rows: [1, 100] })).toBe('rangeError');
    expect(validateRule({ ...rule, rows: [1, 2.1] })).toBe('rangeError');
    expect(validateRule({ ...rule, startPut: 2_147_483_647 })).toBe(
      'orderError',
    );
    rule.layers = [1, 11];
    expect(() => generateBins(rule, defaults)).toThrow('limit');
  });
  it('指明手工编辑后的首个重复编码或条码所在行', () => {
    const bins = generateBins({ ...initialRule(), layers: [1, 3] }, defaults);
    const [first] = bins;
    if (!first) throw new Error('Missing first bin');
    expect(validatePreview([...bins, { ...first }])).toEqual({
      index: 3,
      reason: 'duplicateCode',
    });
    expect(
      validatePreview([...bins, { ...first, wareBinCode: 'new' }]),
    ).toEqual({ index: 3, reason: 'duplicateBarcode' });
    expect(validatePreview([{ ...first, wareBinName: ' ' }])?.reason).toBe(
      'invalidPreview',
    );
  });
});

describe('库位跨页选择及批量修改', () => {
  it('翻页重查不覆盖选择时版本，超出上限时不增加任何一项', () => {
    const selected = new Map();
    const page = Array.from({ length: 500 }, (_, i) => ({
      wareBinId: String(i),
      version: 1,
    }));
    const next = Array.from({ length: 500 }, (_, i) => ({
      wareBinId: String(i + 500),
      version: 2,
    }));
    expect(toggleSelection(selected, page, true)).toBe(true);
    expect(toggleSelection(selected, next, true)).toBe(true);
    expect(
      toggleSelection(selected, [{ wareBinId: '0', version: 8 }], true),
    ).toBe(true);
    expect(selected.get('0').version).toBe(1);
    expect(
      toggleSelection(selected, [{ wareBinId: 'NEW', version: 1 }], true),
    ).toBe(false);
    expect(selected.size).toBe(1000);
    expect(toggleSelection(selected, page, false)).toBe(true);
    expect(selected.size).toBe(500);
  });
  it('明确写入零值和停用，空值跳过，尺寸必须完整', () => {
    const result = selectedChanges({
      enabled: false,
      maxPalletQty: 0,
      maxQty: undefined,
      sizeUnit: '',
    });
    expect(result).toEqual({ enabled: false, maxPalletQty: 0 });
    expect(validateChanges(result)).toBeUndefined();
    expect(validateChanges({})).toBe('noChanges');
    expect(validateChanges({ wareBinLength: 0 })).toBe('sizeError');
    expect(
      validateChanges({
        wareBinLength: 2,
        wareBinWidth: 1,
        wareBinHeight: 1.5,
        sizeUnit: '003',
      }),
    ).toBeUndefined();
  });
});
