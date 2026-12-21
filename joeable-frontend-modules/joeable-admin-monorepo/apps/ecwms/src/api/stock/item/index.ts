import type { PageQuery, PageResult } from '@vben/types';

import type { StockQuery, StockRow } from './model';

import { requestClient } from '@joeable/core/api/request';

const base = '/stock/item';
export function stockSummary(params: StockQuery, signal: AbortSignal) {
  return requestClient.get<PageResult<StockRow>>(`${base}/page`, {
    params,
    signal,
  });
}
export function stockDetails(params: StockQuery, signal: AbortSignal) {
  return requestClient.get<PageResult<StockRow>>(`${base}/details`, {
    params,
    signal,
  });
}
export function stockTotals(
  params: PageQuery & { warehouseId?: string },
  signal: AbortSignal,
) {
  return requestClient.get<StockRow[]>(`${base}/totals`, {
    params,
    signal,
  });
}
