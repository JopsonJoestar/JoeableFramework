import { describe, expect, it, vi } from 'vitest';

import { status, trend } from './cost-rent-summary';

vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));

describe('仓租试算证据', () => {
  it('已生成的历史版本与新增、未变化和差异预览分别展示', () => {
    expect(status({ costRentDayId: 'stored' })).toBe('stored');
    expect(status({})).toBe('new');
    expect(status({ changed: false })).toBe('same');
    expect(status({ changed: true })).toBe('changed');
  });
  it('免租到期日没有收发流水时也显示转入后的水平线', () => {
    const points = trend(
      {
        openingValue: 180,
        closingValue: 180,
        billableOpening: '100.000000',
        maturedValue: '80',
        billableClosing: '180',
      },
      [],
    );
    expect(points.map((item) => [item.label, item.billable])).toEqual([
      ['00:00:00', 180],
      ['24:00:00', 180],
    ]);
  });
  it('装车按当地实际时间定位对应库存事件', () => {
    const points = trend(
      {
        openingValue: 100,
        closingValue: 60,
        billableOpening: 100,
        maturedValue: 0,
        billableClosing: 60,
      },
      [
        {
          stockEventId: 'load',
          eventTime: '2024-02-01 09:00:00',
          businessTime: '2024-01-31 13:07:08',
          bizNo: 'OUT',
          physical: '60',
          billable: '60',
          movements: [],
        },
      ],
    );
    expect(points[1]).toEqual({
      label: '13:07:08',
      stockEventId: 'load',
      physical: 60,
      billable: 60,
    });
  });
});
