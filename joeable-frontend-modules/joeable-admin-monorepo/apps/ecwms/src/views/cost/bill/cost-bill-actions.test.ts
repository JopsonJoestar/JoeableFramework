import type { BillItem } from '#/api/cost/bill/model';

import { describe, expect, it } from 'vitest';

import {
  billActions,
  lineGroup,
  money,
  visibleLines,
} from './cost-bill-actions';
describe('费用对账界面', () => {
  it('按币别精度显示舍入后金额，不损失高位和尾数', () => {
    expect(money('1.000000', 0)).toEqual('1');
    expect(money('8', 2)).toEqual('8.00');
    expect(money('-99999999999999.999998', 6)).toEqual(
      '-99999999999999.999998',
    );
  });
  it('作废和对账完成无后续流程，异议仅允许处理后再次对账', () => {
    expect(billActions(-100)).toEqual([]);
    expect(billActions(0)).toEqual(['audit', 'cancel']);
    expect(billActions(10)).toEqual(['reconcile']);
    expect(billActions(20)).toEqual(['confirm', 'dispute']);
    expect(billActions(30)).toEqual(['reconcile']);
    expect(billActions(100)).toEqual([]);
  });
  it('重算前的明细进入历史，手工与自动计费分开并按单号或商品查询', () => {
    const item: BillItem = {
      costItemId: 'old',
      businessNode: 'STORAGE',
      generationType: 'AUTOMATIC',
      costBasis: 'VOLUME',
      costRateCode: 'STORAGE',
      costValue: 2,
      amount: '1.01',
      currencyCode: '142',
      cancelTime: '2026-02-01',
    };
    const live = {
      ...item,
      costItemId: 'new',
      cancelTime: undefined,
      skuCode: 'ZZ-001',
      locoutLoadNo: 'LD2',
    };
    const manual = { ...live, costItemId: 'manual', generationType: 'MANUAL' };
    expect(lineGroup(manual)).toBe('manualLines');
    expect(
      visibleLines([item, live, manual], 'rent', { keyword: 'zz' }),
    ).toEqual([live]);
    expect(
      visibleLines([item, live, manual], 'rent', { keyword: 'ld2' }),
    ).toEqual([live]);
    expect(visibleLines([item, live, manual], 'history', {})).toEqual([item]);
    expect(
      visibleLines([item, live, manual], 'manualLines', {
        businessNode: 'MOVING',
      }),
    ).toEqual([]);
  });
});
