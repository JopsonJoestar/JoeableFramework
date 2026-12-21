import { describe, expect, it } from 'vitest';

import { contractDraft, contractPayload } from './cost-contract-draft';

describe('费用合同提交', () => {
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
