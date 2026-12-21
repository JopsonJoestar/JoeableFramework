import { describe, expect, it } from 'vitest';

import { rateDraft, ratePayload } from './cost-rate-draft';

describe('费用条款提交', () => {
  it('切换普通计价时保留编辑中的阶梯但不提交旧阶梯', () => {
    const model = rateDraft();
    model.price = '0';
    model.costBasis = 'ORDER';
    model.costUnit = '011';
    model.ranges = [{ rangeStart: 0, price: '3.000001' }];
    const payload = ratePayload(model);
    expect(payload.ranges).toEqual([]);
    expect(payload.costUnit).toBeUndefined();
    expect(payload.price).toBe('0');
    expect(model.ranges).toHaveLength(1);
  });
  it('保留六位小数、零价阶梯与每日最低收费周期', () => {
    const model = rateDraft();
    model.businessNodes = ['STORAGE'];
    model.formulaCode = 'PROGRESSIVE';
    model.ranges = [
      { rangeStart: 0, rangeEnd: '100.000001', price: 0 },
      { rangeStart: '100.000001', price: '999999999999.999999' },
    ];
    model.price = '9';
    expect(ratePayload(model)).toMatchObject({
      ranges: model.ranges,
      minimumCycle: 'DAILY',
      price: undefined,
    });
    model.chargeScope = 'PERIOD';
    expect(ratePayload(model).minimumCycle).toBe('PERIOD');
  });
});
