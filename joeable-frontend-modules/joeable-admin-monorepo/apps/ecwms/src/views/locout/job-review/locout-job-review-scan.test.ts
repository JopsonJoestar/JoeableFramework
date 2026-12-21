import type { PickRow } from '#/api/locout/job-pick/model';
import type { ReviewDetail } from '#/api/locout/job-review/model';

import { describe, expect, it } from 'vitest';

import { matchScan, progressByUnit } from './locout-job-review-scan';
const first = {
  locoutJobPickItemId: 'p1',
  skuCode: '001',
  qtyUnit: '070',
  pickQty: '0.96',
  reviewQty: '0.04',
  locoutStatus: 45,
} as PickRow;
const job = {
  items: [
    first,
    {
      ...first,
      locoutJobPickItemId: 'p2',
      qtyUnit: '011',
      pickQty: '100',
      reviewQty: '0',
    },
  ],
  codes: [{ barcode: 'outer', qty: 24, locoutJobPickItemId: 'p2' }],
} as ReviewDetail;
describe('打包复核扫码', () => {
  it('保留有歧义的来源，精确匹配条码及包装倍率', () => {
    expect(matchScan(job, '001')).toHaveLength(2);
    expect(matchScan(job, '1')).toHaveLength(0);
    expect(matchScan(job, 'outer')).toEqual([{ row: job.items[1], qty: 24 }]);
    expect(
      matchScan({ ...job, items: [{ ...first, reviewQty: '0.96' }] }, '001'),
    ).toHaveLength(0);
  });
  it('按主单位显示待复核量', () => {
    expect(progressByUnit(job)).toEqual([
      { unit: '070', picked: '0.96', reviewed: '0.04', remaining: '0.92' },
      { unit: '011', picked: '100', reviewed: '0', remaining: '100' },
    ]);
  });
});
