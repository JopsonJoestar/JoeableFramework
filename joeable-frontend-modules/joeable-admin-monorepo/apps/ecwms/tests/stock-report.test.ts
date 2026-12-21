import type { ReportResult } from '../src/api/stock/shared/report/model';

import { describe, expect, it } from 'vitest';

import resources from '../src/resources/stock.json';
import {
  bands,
  defaultLimits,
  drillFilters,
  submitted,
  unit,
} from '../src/views/stock/shared/report/stock-report-filters';

const result: ReportResult = {
  total: 1,
  items: [],
  cutoff: 1_800_000_000_000,
  startDate: '2026-01-01',
  endDate: '2026-01-09',
  today: '2026-12-19',
  timeZone: 'Asia/Shanghai',
};
const row = {
  warehouseId: 'W',
  skuId: 'A',
  qtyUnit: '011',
  weightUnit: '035',
  batchNo: 'A1',
  qcStatus: 'NORMAL',
};

describe('库存报表追溯', () => {
  it('原菜单和六个报表使用独立权限', () => {
    const menus = resources.children[0].children;
    expect(menus.map((x) => x.routePath)).toEqual(
      [
        'item',
        'inbound',
        'outbound',
        'snapshot',
        'balance',
        'aging',
        'expiry',
      ].map((key) => `/stock/${key}`),
    );
    for (const menu of menus.slice(1)) {
      const prefix = menu.permission.slice(0, -4);
      expect(menu.children.map((x) => x.permission)).toEqual(
        [
          'Details',
          'Totals',
          ...(menu.routeName === 'StockAging' ? ['Distribution'] : []),
        ].map((key) => prefix + key),
      );
    }
  });
  it('仓库自然日、原查询截止、指标和批次精确传递', () => {
    const filters = { metric: 'GROSS', sku: 'A' };
    const opening = drillFilters(
      'Balance',
      row,
      filters,
      result,
      'opening',
      true,
    );
    expect(opening.target).toBe('Snapshot');
    expect(opening.filters).toMatchObject({
      ...row,
      endDate: '2025-12-31',
      cutoff: result.cutoff,
      exactBatch: true,
      metric: 'GROSS',
    });
    expect(
      drillFilters('Balance', row, filters, result, 'closing', true).filters
        .endDate,
    ).toBe('2026-01-09');
    expect(
      drillFilters('Balance', row, filters, result, 'inbound', false).target,
    ).toBe('Inbound');
    expect(
      drillFilters('Balance', row, filters, result, 'outbound', false).target,
    ).toBe('Outbound');
    expect(
      drillFilters('Balance', row, filters, result, 'loss', false).filters
        .adjustment,
    ).toBe('LOSS');
    expect(unit(row, 'opening', 'GROSS')).toBe('035');
    expect(unit(row, 'closing')).toBe('011');
    expect(filters).toEqual({ metric: 'GROSS', sku: 'A' });
  });
  it('保留零天预警和日期范围', () => {
    expect(submitted({ warningDays: 0 }, 'Expiry')).toEqual({ warningDays: 0 });
    expect(
      submitted({ period: ['2026-01-02', '2026-01-09'] }, 'Inbound'),
    ).toEqual({ startDate: '2026-01-02', endDate: '2026-01-09' });
  });
  it('分段上限闭合，区间下钻保留完整分界', () => {
    expect(bands(defaultLimits)).toEqual([
      '0–30',
      '31–60',
      '61–90',
      '91–180',
      '181–365',
      '>365',
    ]);
    expect(submitted({ limit1: 30 }, 'Aging')).toBeUndefined();
    expect(submitted({ limit0: 0 }, 'Aging')).toBeUndefined();
    const values = submitted({ limit0: 15 }, 'Aging') ?? {};
    expect(
      drillFilters('Aging', row, values, result, 'bucket5', false).filters,
    ).toMatchObject({ limits: '15,60,90,180,365', bucket: 5 });
  });
});
