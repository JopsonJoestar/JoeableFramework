import { describe, expect, it } from 'vitest';

import { measuredFacts, readSnapshot } from './cost-bill-evidence';

describe('计价依据追溯', () => {
  it('按原始来源还原作业单及计量，保留零计费的去重行', () => {
    const rows = measuredFacts(
      '[{"value":0,"source":{"jobNo":"OJ01","loadNo":"L01","eventId":"A","qty":50}}]',
    );
    expect(rows).toMatchObject([
      { locJobNo: 'OJ01', locoutLoadNo: 'L01', costValue: '0', qty: '50' },
    ]);
  });
  it('按仓租日期关联快照版本，手工费用没有自动来源明细', () => {
    expect(
      measuredFacts(
        '{"days":[{"rentDate":"2026-01-02","revisionNo":3}],"facts":[{"date":"2026-01-02","value":1.5}]}',
      ),
    ).toMatchObject([
      { businessTime: '2026-01-02', costValue: '1.5', revisionNo: '3' },
    ]);
    expect(measuredFacts('{"amount":1.5}')).toEqual([]);
    expect(readSnapshot('bad')).toBeUndefined();
  });
});
