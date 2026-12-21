import type { CountGroup } from '#/api/locner/count/model';

import { describe, expect, it } from 'vitest';

import { allocations, difference, losses } from './locner-count-variance';

const group: CountGroup = {
  countGroupId: 'A',
  wareBinId: 'A',
  wareBinCode: 'A',
  roundNo: 2,
  stockQty: '100',
  groupQty: '98',
  sources: [
    {
      locnerCountItemId: 'a',
      stockOriginId: 'in1',
      stockItemId: 'source1',
      stockQty: 60,
      maxLossQty: 60,
    },
    {
      locnerCountItemId: 'b',
      stockOriginId: 'in2',
      stockItemId: 'source2',
      stockQty: 40,
      maxLossQty: 1,
    },
  ],
};
describe('盘点差异审核', () => {
  it('区分未盘、盲盘和零库存', () => {
    expect(difference({ ...group, stockQty: null })).toBeUndefined();
    expect(difference({ ...group, groupQty: null })).toBeUndefined();
    expect(difference({ ...group, groupQty: 0 })).toBe('-100');
    expect(difference({ ...group, stockQty: '0', groupQty: '0.000001' })).toBe(
      '+0.000001',
    );
  });
  it('不同库位的盘盈不抵扣盘亏', () => {
    const rows = [group, { ...group, countGroupId: 'B', groupQty: 102 }];
    expect(losses(rows)).toHaveLength(2);
    expect(allocations(rows, {})).toBeUndefined();
    expect(allocations(rows, { a: 1, b: 1 })).toEqual([
      { locnerCountItemId: 'a', lossQty: '1' },
      { locnerCountItemId: 'b', lossQty: '1' },
    ]);
  });
  it('来源可用余额和分摊总数按六位小数校验', () => {
    expect(allocations([group], { b: 2 })).toBeUndefined();
    expect(allocations([group], { a: 1.5, b: '-0.5' })).toBeUndefined();
    expect(allocations([group], { a: '2.0000001' })).toBeUndefined();
    expect(allocations([group], { a: '1.999999' })).toBeUndefined();
    expect(allocations([group], { a: '1.999999', b: '0.000001' })).toHaveLength(
      2,
    );
  });
});
