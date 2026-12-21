import { describe, expect, it } from 'vitest';

import {
  contractDraft,
  contractPayload,
  rateDraft,
  ratePayload,
} from './draft';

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
  it('收入合同移除服务商和展示字段，保留明确的零优先级、普通属性及停用状态', () => {
    const model = contractDraft();
    model.serviceRole = 'CARRIER';
    model.rates = [
      {
        costRateId: 'R',
        rateName: '档案名称',
        ratePriority: 0,
        bonded: false,
        enabled: false,
      },
    ];
    const payload = contractPayload(model);
    expect(payload.serviceRole).toBeUndefined();
    expect(payload.rates[0]).toMatchObject({
      costRateId: 'R',
      ratePriority: 0,
      bonded: false,
      enabled: false,
    });
    expect(payload.rates[0]).not.toHaveProperty('rateName');
    expect(payload.freeDays).toBe(0);
    expect(payload.settlementDay).toBe(1);
  });
});
