import type { ContractPreview } from '#/api/cost/calculate/model';

import { describe, expect, it } from 'vitest';

import {
  basisCounts,
  readyContracts,
  unmatched,
} from './cost-calculate-preview';

describe('费用核算确认范围', () => {
  const open: ContractPreview = {
    costContractId: 'A',
    closed: false,
    fingerprint: 'preview',
    errors: [],
    lines: [],
    sources: [],
    rentDays: 1,
  };
  it('整份合同有错误、账期未结束或无业务依据时排除，保留正常合同签名', () => {
    const accepted = readyContracts(
      [
        open,
        { ...open, costContractId: 'B', closed: true, errors: ['单位缺失'] },
        { ...open, costContractId: 'C', closed: true, rentDays: 0 },
        {
          ...open,
          costContractId: 'D',
          closed: true,
          lines: [
            {
              item: {
                costRateCode: 'LOADING',
                generationType: 'AUTOMATIC',
                costValue: '10',
                amount: '100',
                costBasis: 'GROSS',
                currencyCode: '142',
                businessNode: 'LOADING',
              },
              trace: {},
            },
          ],
        },
        { ...open, costContractId: 'E', closed: true },
      ],
      '2026-01-01',
    );
    expect(accepted).toEqual([
      {
        costContractId: 'D',
        date: '2026-01-01',
        fingerprint: 'preview',
        eventKey: expect.stringMatching(/^[\da-f]{32}$/),
      },
    ]);
  });
  it('历史业务全部冲销仍可重新核算', () => {
    expect(
      readyContracts(
        [{ ...open, closed: true, costNo: 'FC', rentDays: 0 }],
        '2026-01-01',
      ),
    ).toHaveLength(1);
  });
  it('按节点独立统计作业和执行次数，区分未匹配、跨期和异常来源', () => {
    const base = {
      businessNode: 'LOADING',
      businessTime: '2026-01-02 12:00:00',
      eventId: 'batch1',
      locJobNo: 'OJ001',
      matched: [],
    };
    const rows = [
      base,
      { ...base, matched: ['LOADING'] },
      { ...base, eventId: 'batch2', pending: true },
      { ...base, businessNode: 'MOVING', error: '缺少计量' },
    ];
    expect(rows.filter((row) => unmatched(row))).toEqual([base]);
    expect(basisCounts(rows)).toEqual([
      { businessNode: 'LOADING', jobs: 1, events: 2 },
      { businessNode: 'MOVING', jobs: 1, events: 1 },
    ]);
  });
});
