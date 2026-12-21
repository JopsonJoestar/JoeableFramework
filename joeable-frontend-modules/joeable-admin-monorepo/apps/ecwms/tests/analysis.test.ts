import type { AnalysisResult } from '../src/api/analysis/shared/query/model';

import { describe, expect, it, vi } from 'vitest';

import {
  comparison,
  format,
  normalize,
  reportQuery,
  trendRows,
} from '../src/components/analysis/analysis-metrics';
vi.mock('@joeable/core/locales', () => ({ $t: (key: string) => key }));
const data: AnalysisResult = {
  warehouseId: 'QA9W',
  warehouseName: 'QA9',
  timeZone: 'Asia/Shanghai',
  cutoff: 1234,
  today: '2026-12-20',
  restricted: false,
  total: 6,
  pending: {},
  startDate: '2026-01-02',
  endDate: '2026-01-09',
  items: [
    ['01', 100],
    ['05', 80],
    ['07', -60],
    ['08', 5],
    ['09', -2],
  ].map(([day, amount]) => ({ label: `2026-01-${day}`, amount, unit: '011' })),
};
describe('经营分析', () => {
  it('无流水日沿用昨日库存，按单位隔离', () => {
    const days = trendRows(
      {
        ...data,
        items: [...data.items, { unit: 'kg', amount: 50, label: '2026-01-06' }],
      },
      '011',
      true,
    );
    expect(days.map((r) => r.closing)).toEqual([
      100, 100, 100, 180, 180, 120, 125, 123,
    ]);
    const sum = days.reduce((n, r) => n + Number(r.closing), 0);
    expect(sum / days.length).toBe(128.5);
    expect(format({ turnover: (60 * days.length) / sum }, 'turnover')).toBe(
      '0.4669',
    );
    expect(format({ days: sum / 60 }, 'days')).toBe('17.13');
  });
  it('零值与缺失不混淆', () => {
    expect(comparison(1, 0)).toBe('analysis.added');
    expect(format({ turnover: 0, average: 5 }, 'turnover')).toBe('0.0000');
    expect(format({ outbound: 0, average: 5 }, 'days')).toBe('analysis.unsold');
    expect(format({ outbound: 20, average: 0 }, 'turnover')).toBe(
      'analysis.noAverage',
    );
    expect(format({ inconsistent: true }, 'days')).toBe('analysis.negative');
    expect(format({ missingMeasure: true }, 'amount')).toBe('analysis.missing');
    expect(format({ share: 0 }, 'share')).toBe('0.00%');
  });
  it('保留原统计截止、来源维度及零天预警', () => {
    const params = normalize({
      dates: [data.startDate, data.endDate],
      warningDays: 0,
      sku: '',
    });
    expect(params).toEqual({
      startDate: data.startDate,
      endDate: data.endDate,
      period: 'CUSTOM',
      warningDays: 0,
    });
    expect(
      reportQuery(data, params, { quality: 'NORMAL', skuId: 'a' }),
    ).toMatchObject({
      warehouseId: 'QA9W',
      cutoff: '1234',
      warningDays: '0',
      skuId: 'a',
      qcStatus: 'NORMAL',
    });
  });
});
